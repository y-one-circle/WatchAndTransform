package io.github.yonecircle.watchtransform;

import java.util.ArrayList;

import org.springframework.stereotype.Service;

import io.github.yonecircle.watchtransform.dto.SettingSaveRequest;
import io.github.yonecircle.watchtransform.exception.ValidationException;

@Service
public class SettingSaveRequestValidator {
    //DBへのsaveリクエストの入力チェック
    public void validateForSave(SettingSaveRequest dto) throws ValidationException {

        ArrayList<String> valiMsgList = new ArrayList<>();

        if (dto.getSettingName() == null || dto.getSettingName().isBlank()) {
            valiMsgList.add("設定名が入力されていません");
        } else if(dto.getSettingName().length() > 100) {
            valiMsgList.add("設定名が100文字を超えています   " + dto.getSettingName().length() + "文字");
        }

        if (dto.getSuffixMode() == null) {
            valiMsgList.add("SuffixModeが選択されていません");
        }

        if (valiMsgList.isEmpty()) {
            return ;
        } else {
            throw new ValidationException(String.join(" ", valiMsgList));
        }
    }
}
