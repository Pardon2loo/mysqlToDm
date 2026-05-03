package ly.dms.dm.entity.user;

import com.alibaba.fastjson.annotation.JSONField;

import java.io.Serializable;

/**
 * 中台统一登录的返回值
 */
public class CenterSSOAuthRspDTO implements Serializable {
    @JSONField(name = "access_token")
    String accessToken;
    @JSONField(name = "token_type")
    String tokenType;
    @JSONField(name = "expires_in")
    Long expiresIn;

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public Long getExpiresIn() {
        return expiresIn;
    }

    public void setExpiresIn(Long expiresIn) {
        this.expiresIn = expiresIn;
    }
}
