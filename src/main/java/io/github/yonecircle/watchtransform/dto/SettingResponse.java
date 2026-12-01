package io.github.yonecircle.watchtransform.dto;

public class SettingResponse {

    private long id;
    private String settingName;
    public long getId() {
        return id;
    }
    public void setId(long id) {
        this.id = id;
    }
    public String getSettingName() {
        return settingName;
    }
    public void setSettingName(String settingName) {
        this.settingName = settingName;
    }
    
    //コンストラクタ
    public SettingResponse(long id, String settingName) {
        this.id = id;
        this.settingName = settingName;
    }

}
