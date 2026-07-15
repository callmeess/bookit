package main

import (
	"context"
	"encoding/json"
	"fmt"
	"log"
	"net/http"
	"os"
	"strconv"
	"time"

	"github.com/gin-gonic/gin"
	"github.com/jackc/pgx/v5/pgxpool"
	"github.com/redis/go-redis/v9"
)

type Flight struct {
	FlightID       int64   `json:"flight_id"`
	FlightNumber   string  `json:"flight_number"`
	AirlineName    string  `json:"airline_name"`
	DepartureCity  string  `json:"departure_city"`
	DepartureCode  string  `json:"departure_code"`
	ArrivalCity    string  `json:"arrival_city"`
	ArrivalCode    string  `json:"arrival_code"`
	DepartureTime  string  `json:"departure_time"`
	ArrivalTime    string  `json:"arrival_time"`
	Price          float64 `json:"price"`
	AvailableSeats int     `json:"available_seats"`
	TravelClass    string  `json:"travel_class"`
}

type SearchRequest struct {
	DepartureCode string `form:"departure" binding:"required"`
	ArrivalCode   string `form:"arrival" binding:"required"`
	Date          string `form:"date" binding:"required"`
	TravelClass   string `form:"class"`
	MinPrice      string `form:"min_price"`
	MaxPrice      string `form:"max_price"`
	SortBy        string `form:"sort_by"`
	SortOrder     string `form:"sort_order"`
	Page          string `form:"page"`
	PageSize      string `form:"page_size"`
}

type SearchResponse struct {
	Flights    []Flight `json:"flights"`
	Total      int      `json:"total"`
	Page       int      `json:"page"`
	PageSize   int      `json:"page_size"`
	TotalPages int      `json:"total_pages"`
}

type HealthResponse struct {
	Status    string `json:"status"`
	Service   string `json:"service"`
	Database  string `json:"database"`
	Cache     string `json:"cache"`
	Timestamp string `json:"timestamp"`
}

var (
	db  *pgxpool.Pool
	rdb *redis.Client
	ctx = context.Background()
)

func main() {
	// Initialize database
	initDB()
	defer db.Close()

	// Initialize Redis
	initRedis()
	defer rdb.Close()

	// Setup Gin router
	r := gin.Default()

	// Health check endpoint
	r.GET("/health", healthCheck)

	// Search endpoints
	r.GET("/api/v1/flights/search", searchFlights)
	r.GET("/api/v1/flights/:id", getFlightById)

	// Start server
	port := os.Getenv("HTTP_PORT")
	if port == "" {
		port = "8083"
	}

	log.Printf("Search service starting on port %s", port)
	if err := r.Run(":" + port); err != nil {
		log.Fatalf("Failed to start server: %v", err)
	}
}

func initDB() {
	host := getEnv("POSTGRES_HOST", "localhost")
	port := getEnv("POSTGRES_PORT", "5432")
	dbname := getEnv("POSTGRES_DB", "bookit_booking")
	user := getEnv("POSTGRES_USER", "postgres")
	password := getEnv("POSTGRES_PASSWORD", "postgres")

	connStr := fmt.Sprintf("postgres://%s:%s@%s:%s/%s", user, password, host, port, dbname)

	var err error
	config, err := pgxpool.ParseConfig(connStr)
	if err != nil {
		log.Fatalf("Unable to parse config: %v", err)
	}

	config.MaxConns = 10
	config.MinConns = 2
	config.MaxConnLifetime = time.Hour
	config.MaxConnIdleTime = 30 * time.Minute

	db, err = pgxpool.NewWithConfig(ctx, config)
	if err != nil {
		log.Fatalf("Unable to create connection pool: %v", err)
	}

	if err = db.Ping(ctx); err != nil {
		log.Fatalf("Unable to ping database: %v", err)
	}

	log.Println("Connected to PostgreSQL database")
}

func initRedis() {
	host := getEnv("REDIS_HOST", "localhost")
	port := getEnv("REDIS_PORT", "6379")

	rdb = redis.NewClient(&redis.Options{
		Addr:     fmt.Sprintf("%s:%s", host, port),
		Password: "",
		DB:       0,
	})

	if err := rdb.Ping(ctx).Err(); err != nil {
		log.Fatalf("Unable to connect to Redis: %v", err)
	}

	log.Println("Connected to Redis")
}

func healthCheck(c *gin.Context) {
	dbStatus := "healthy"
	cacheStatus := "healthy"

	if err := db.Ping(ctx); err != nil {
		dbStatus = "unhealthy"
	}

	if err := rdb.Ping(ctx).Err(); err != nil {
		cacheStatus = "unhealthy"
	}

	status := "healthy"
	if dbStatus != "healthy" || cacheStatus != "healthy" {
		status = "degraded"
	}

	c.JSON(http.StatusOK, HealthResponse{
		Status:    status,
		Service:   "search-service",
		Database:  dbStatus,
		Cache:     cacheStatus,
		Timestamp: time.Now().UTC().Format(time.RFC3339),
	})
}

func searchFlights(c *gin.Context) {
	var req SearchRequest
	if err := c.ShouldBindQuery(&req); err != nil {
		c.JSON(http.StatusBadRequest, gin.H{"error": err.Error()})
		return
	}

	// Parse pagination
	page := 1
	pageSize := 20
	if req.Page != "" {
		if p, err := strconv.Atoi(req.Page); err == nil && p > 0 {
			page = p
		}
	}
	if req.PageSize != "" {
		if ps, err := strconv.Atoi(req.PageSize); err == nil && ps > 0 && ps <= 100 {
			pageSize = ps
		}
	}

	// Generate cache key
	cacheKey := fmt.Sprintf("search:%s:%s:%s:%s", req.DepartureCode, req.ArrivalCode, req.Date, req.TravelClass)

	// Try to get from cache
	cached, err := rdb.Get(ctx, cacheKey).Result()
	if err == nil {
		var response SearchResponse
		if json.Unmarshal([]byte(cached), &response) == nil {
			c.JSON(http.StatusOK, response)
			return
		}
	}

	// Build query
	query := `
		SELECT 
			f.flight_id,
			f.flight_number,
			a.airline_name,
			da.city as departure_city,
			da.airport_code as departure_code,
			aa.city as arrival_city,
			aa.airport_code as arrival_code,
			fi.departure_time,
			fi.arrival_time,
			COALESCE(s.price, 0) as price,
			COALESCE(s.available_seats, 0) as available_seats,
			COALESCE(s.travel_class, 'ECONOMY') as travel_class
		FROM flights f
		JOIN airlines a ON f.airline_id = a.airline_id
		JOIN airports da ON f.departure_airport_id = da.airport_id
		JOIN airports aa ON f.arrival_airport_id = aa.airport_id
		JOIN flight_instances fi ON f.flight_id = fi.flight_id
		LEFT JOIN seats s ON fi.aircraft_id = s.aircraft_id
		WHERE da.airport_code = $1
		AND aa.airport_code = $2
		AND fi.departure_time::date = $3
		AND fi.status != 'CANCELLED'
	`

	args := []interface{}{req.DepartureCode, req.ArrivalCode, req.Date}
	argIndex := 4

	if req.TravelClass != "" {
		query += fmt.Sprintf(" AND s.travel_class = $%d", argIndex)
		args = append(args, req.TravelClass)
		argIndex++
	}

	if req.MinPrice != "" {
		if minPrice, err := strconv.ParseFloat(req.MinPrice, 64); err == nil {
			query += fmt.Sprintf(" AND s.price >= $%d", argIndex)
			args = append(args, minPrice)
			argIndex++
		}
	}

	if req.MaxPrice != "" {
		if maxPrice, err := strconv.ParseFloat(req.MaxPrice, 64); err == nil {
			query += fmt.Sprintf(" AND s.price <= $%d", argIndex)
			args = append(args, maxPrice)
			argIndex++
		}
	}

	// Add sorting
	orderBy := "fi.departure_time"
	if req.SortBy != "" {
		switch req.SortBy {
		case "price":
			orderBy = "s.price"
		case "duration":
			orderBy = "fi.arrival_time - fi.departure_time"
		case "departure":
			orderBy = "fi.departure_time"
		}
	}

	sortOrder := "ASC"
	if req.SortOrder == "desc" {
		sortOrder = "DESC"
	}

	query += fmt.Sprintf(" ORDER BY %s %s", orderBy, sortOrder)

	// Count total
	countQuery := fmt.Sprintf("SELECT COUNT(*) FROM (%s) as subq", query)
	var total int
	err = db.QueryRow(ctx, countQuery, args...).Scan(&total)
	if err != nil {
		log.Printf("Error counting flights: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "Failed to search flights"})
		return
	}

	// Add pagination
	offset := (page - 1) * pageSize
	query += fmt.Sprintf(" LIMIT $%d OFFSET $%d", argIndex, argIndex+1)
	args = append(args, pageSize, offset)

	// Execute query
	rows, err := db.Query(ctx, query, args...)
	if err != nil {
		log.Printf("Error searching flights: %v", err)
		c.JSON(http.StatusInternalServerError, gin.H{"error": "Failed to search flights"})
		return
	}
	defer rows.Close()

	var flights []Flight
	for rows.Next() {
		var f Flight
		err := rows.Scan(
			&f.FlightID,
			&f.FlightNumber,
			&f.AirlineName,
			&f.DepartureCity,
			&f.DepartureCode,
			&f.ArrivalCity,
			&f.ArrivalCode,
			&f.DepartureTime,
			&f.ArrivalTime,
			&f.Price,
			&f.AvailableSeats,
			&f.TravelClass,
		)
		if err != nil {
			log.Printf("Error scanning flight: %v", err)
			continue
		}
		flights = append(flights, f)
	}

	if flights == nil {
		flights = []Flight{}
	}

	response := SearchResponse{
		Flights:    flights,
		Total:      total,
		Page:       page,
		PageSize:   pageSize,
		TotalPages: (total + pageSize - 1) / pageSize,
	}

	// Cache the response for 5 minutes
	responseJSON, _ := json.Marshal(response)
	rdb.Set(ctx, cacheKey, responseJSON, 5*time.Minute)

	c.JSON(http.StatusOK, response)
}

func getFlightById(c *gin.Context) {
	flightID := c.Param("id")

	var f Flight
	err := db.QueryRow(ctx, `
		SELECT 
			f.flight_id,
			f.flight_number,
			a.airline_name,
			da.city as departure_city,
			da.airport_code as departure_code,
			aa.city as arrival_city,
			aa.airport_code as arrival_code,
			fi.departure_time,
			fi.arrival_time,
			COALESCE(s.price, 0) as price,
			COALESCE(s.available_seats, 0) as available_seats,
			COALESCE(s.travel_class, 'ECONOMY') as travel_class
		FROM flights f
		JOIN airlines a ON f.airline_id = a.airline_id
		JOIN airports da ON f.departure_airport_id = da.airport_id
		JOIN airports aa ON f.arrival_airport_id = aa.airport_id
		JOIN flight_instances fi ON f.flight_id = fi.flight_id
		LEFT JOIN seats s ON fi.aircraft_id = s.aircraft_id
		WHERE f.flight_id = $1
	`, flightID).Scan(
		&f.FlightID,
		&f.FlightNumber,
		&f.AirlineName,
		&f.DepartureCity,
		&f.DepartureCode,
		&f.ArrivalCity,
		&f.ArrivalCode,
		&f.DepartureTime,
		&f.ArrivalTime,
		&f.Price,
		&f.AvailableSeats,
		&f.TravelClass,
	)
	if err != nil {
		c.JSON(http.StatusNotFound, gin.H{"error": "Flight not found"})
		return
	}

	c.JSON(http.StatusOK, f)
}

func getEnv(key, defaultValue string) string {
	if value := os.Getenv(key); value != "" {
		return value
	}
	return defaultValue
}
