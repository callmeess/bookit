package com.bookit.Api.services.User;

import com.bookit.Api.services.dto.Auth.AccountReMailModel;
import com.bookit.Api.services.dto.Auth.AccountRePasswordModel;
import com.bookit.Api.services.dto.Auth.AccountReUsernameModel;
import com.bookit.Api.services.dto.Auth.AccountResponse;
import com.bookit.Api.services.dto.Auth.AuthServiceResult;
import com.bookit.Api.services.dto.Auth.LoginRequestModel;
import com.bookit.Api.services.dto.Auth.RegisterRequestModel;

public interface UserService {
    AuthServiceResult registerUserAndSyncRole(RegisterRequestModel registerRequestModel);

    AuthServiceResult loginUser(LoginRequestModel loginrequest);

    // TODO
    AccountResponse changePassword(AccountRePasswordModel changePasswordRequestModel);

    AccountResponse changeMail(AccountReMailModel changeMailRequestModel);

    AccountResponse changeUsername(AccountReUsernameModel changeUserNameRequestModel);

    AuthServiceResult refreshToken(String refreshToken);

    Long getUserIdFromUsername(String username);

}
