package ly.dms.dm.entity.notice;

/**
 * @author zhanggen
 * @date 2022/1/21 11:49
 */
public class UserLoginEvent {
    private String userId;
    private String type;

    public UserLoginEvent(String userId, String type) {
        this.userId = userId;
        this.type = type;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }
}
