package io.github.yonecircle.watchtransform;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import io.github.yonecircle.watchtransform.dto.SettingDetailResponse;
import io.github.yonecircle.watchtransform.dto.SettingResponse;
import io.github.yonecircle.watchtransform.dto.SettingSaveRequest;
import io.github.yonecircle.watchtransform.dto.StatusResponse;
import io.github.yonecircle.watchtransform.dto.WXExecuteRequest;
import io.github.yonecircle.watchtransform.entity.SettingInfo;
import io.github.yonecircle.watchtransform.exception.SystemException;
import io.github.yonecircle.watchtransform.exception.ValidationException;
import io.github.yonecircle.watchtransform.repository.SettingInfoRepository;

@Controller
public class WXController {

    private final ServiceProcess serviceProcess;
    private final ConfigService configService;
    private final StatusHolder statusHolder;
    private final WXExecuteRequestValidator wxExecuteRequestValidator;
    private final SettingSaveRequestValidator settingSaveRequestValidator;
    private final SettingInfoRepository repository;

    ////////////////////////////////////////////////////////////////////////////////////
    //Controllerが使うクラスを生成する
    //return:無し
    ////////////////////////////////////////////////////////////////////////////////////
    public WXController(ServiceProcess serviceProcess, 
                        ConfigService configService, 
                        StatusHolder statusHolder, 
                        WXExecuteRequestValidator wxExecuteRequestValidator, 
                        SettingSaveRequestValidator settingSaveRequestValidator, 
                        SettingInfoRepository repository) {
        this.serviceProcess = serviceProcess;
        this.configService = configService;
        this.statusHolder = statusHolder;
        this.wxExecuteRequestValidator = wxExecuteRequestValidator;
        this.settingSaveRequestValidator = settingSaveRequestValidator;
        this.repository = repository;                    
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //"index"にアクセスすると、index.htmlを返す
    //return:HTML
    ////////////////////////////////////////////////////////////////////////////////////
    @GetMapping("index")
    public String index() {
        return "index";
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //"executionStatus"にアクセスすると、executionStatus.htmlを返す
    //return:HTML
    //Notes:index.htmlのexecute()でwindow.location.hrefにより遷移する
    ////////////////////////////////////////////////////////////////////////////////////
    @GetMapping("/executionStatus")
    public String executionStatus() {
        return "executionStatus";
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //WX処理（非同期）を開始して200 OKを返す
    //return:ResponseEntity
    //Notes:index画面で実行ボタンを押すと実行される
    //      画面遷移はindex.html側のJSがwindow.location.hrefで行う
    ////////////////////////////////////////////////////////////////////////////////////
    @PostMapping("/api/wx/execute")
    @ResponseBody
    public ResponseEntity<Void> execute(@RequestBody WXExecuteRequest dto) {
        
        //nullまたは空チェック
        wxExecuteRequestValidator.validateNotNullOrEmpty(dto);

        //確認用
        System.out.println("=== execute() called ===");
        System.out.println("endfileFolderPath = " + dto.getEndfileFolderPath());
        System.out.println("resultFolderPath  = " + dto.getTxtFolderPath());
        System.out.println("tempFolderPath    = " + dto.getTempFolderPath());
        System.out.println("returnCode        = " + dto.getReturnCode());
        System.out.println("suffixMode        = " + dto.getSuffixMode());

        try {
            Path endFileDir    = Paths.get(dto.getEndfileFolderPath());
            Path resultFileDir = Paths.get(dto.getTxtFolderPath());
            Path tempFileDir   = Paths.get(dto.getTempFolderPath());

            //watchAndTransformを呼ぶだけで即returnする（@Asyncで別スレッド実行）
            serviceProcess.watchAndTransform(
                endFileDir,
                resultFileDir,
                tempFileDir,
                dto.getReturnCode(),
                dto.getSuffixMode());
                return ResponseEntity.ok().build();
        } catch(InvalidPathException invalidPatgEx) {
            throw new ValidationException("入力されたパスがご使用のOSに対して不正です");
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //JavaScriptのポーリングに対して現在のステータスを返す
    //return:String（WXStatusのenum名）
    ////////////////////////////////////////////////////////////////////////////////////
    @GetMapping("/api/wx/status")
    @ResponseBody
    public StatusResponse getStatus() {
        StatusSnapshot snapshot = statusHolder.getSnapshot();
        StatusResponse res = new StatusResponse();
        res.setStatus(snapshot.status());
        res.setMessage(snapshot.message());

        return res;
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //プロパティファイルの内容を読み込みDTOとして返す
    //return:WXExecuteRequest
    //Notes:index画面が表示されるとJavaScriptが発火し、このメソッドを叩く
    //★★不要になった★★
    ////////////////////////////////////////////////////////////////////////////////////
    @GetMapping("/api/wx/config")
    @ResponseBody
    public WXExecuteRequest loadConfig() throws SystemException {
        Properties props = configService.loadProperties();

        WXExecuteRequest dto = new WXExecuteRequest();
        dto.setEndfileFolderPath(props.getProperty("endfileFolderPath", ""));
        dto.setTxtFolderPath(props.getProperty("txtFolderPath", ""));
        dto.setTempFolderPath(props.getProperty("tempFolderPath", ""));
        dto.setReturnCode(props.getProperty("returnCode", ""));

        return dto;
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //configにPostでアクセスされたら、Path情報をPropertyファイルに保存する
    //return:無し
    //Notes:dtoを受け取ってPropertyとして保存する
    //★★不要になった★★
    ////////////////////////////////////////////////////////////////////////////////////
    @PostMapping("/api/wx/config")
    @ResponseBody
    public void saveConfig(@RequestBody WXExecuteRequest dto) throws SystemException {
        wxExecuteRequestValidator.validateNotNull(dto);
        configService.saveProperties(dto);
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //executionStatus.html表示中に監視停止ボタンが押されると非同期処理Threadを中断させる
    //return:void
    //Notes:「監視停止」ボタンが押されると発火
    ////////////////////////////////////////////////////////////////////////////////////
    @PostMapping("/api/wx/stopwatching")
    @ResponseBody
    public void stopWatching() {
        Thread thread = statusHolder.getThread();
        if (thread == null) {
            throw new ValidationException("現在、ファイル監視はしていません");
        }
        thread.interrupt();
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //settingsにGetでアクセスされたら、IDと設定名の一覧を持ってくる
    //return:
    ////////////////////////////////////////////////////////////////////////////////////
    @ResponseBody
    @GetMapping("/api/wx/settings")
    public List<SettingResponse> settings() {
        List<SettingInfo> settings = repository.findAll();
        List<SettingResponse> responses = new ArrayList<>();
        for (SettingInfo setting : settings) {
            responses.add(new SettingResponse(setting.getId(), setting.getName()));
        }
        return responses;
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //settingsにID付きでGetでアクセスされたら、DB情報から該当IDの情報を持ってくる（仮）
    //return:
    ////////////////////////////////////////////////////////////////////////////////////
    @ResponseBody
    @GetMapping("/api/wx/settings/{id}")
    public ResponseEntity<SettingDetailResponse> getSetting(@PathVariable Long id) {

        Optional<SettingInfo> response = repository.findById(id);
        if (response.isPresent()) {
            SettingDetailResponse detailResponse = new SettingDetailResponse();
            detailResponse.setSettingName(response.get().getName());
            detailResponse.setEndfileFolderPath(response.get().getEndFilePath());
            detailResponse.setTxtFolderPath(response.get().getTextPath());
            detailResponse.setTempFolderPath(response.get().getTempPath());
            detailResponse.setReturnCode(response.get().getReturnCode());
            detailResponse.setSuffixMode(response.get().getSuffixMode());
            //指定したIDが見つかれば200 + DTO
            return ResponseEntity.ok().body(detailResponse);

        } else {
            //指定したIDが見つからない場合は404
            return ResponseEntity.notFound().build();
        }
    }


    ////////////////////////////////////////////////////////////////////////////////////
    //settingsにPostでアクセスされたら、設定情報をDBに保存する
    //return:ResponseEntity<Long>
    //Notes:dtoを受け取ってDBに保存する
    ////////////////////////////////////////////////////////////////////////////////////
    @PostMapping("/api/wx/settings")
    @ResponseBody
    public ResponseEntity<Long> saveSettingInfo(@RequestBody SettingSaveRequest dto) {
        //設定名とSuffixModeのnullまたは空チェック
        settingSaveRequestValidator.validateForSave(dto);
        
        SettingInfo settingInfo = new SettingInfo();
        settingInfo.setName(dto.getSettingName());
        settingInfo.setEndFilePath(dto.getEndfileFolderPath());
        settingInfo.setTextPath(dto.getTxtFolderPath());
        settingInfo.setTempPath(dto.getTempFolderPath());
        settingInfo.setReturnCode(dto.getReturnCode());
        settingInfo.setSuffixMode(dto.getSuffixMode());

        //保存に成功したEntityのidを受け取ってブラウザに返す
        Long id = repository.save(settingInfo).getId();
        return ResponseEntity.ok(id);
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //settingsにDeleteでアクセスされたら、送られたidのレコードをDBから削除する
    //return:ResponseEntity<Void>
    //Notes:
    ////////////////////////////////////////////////////////////////////////////////////
    @DeleteMapping("/api/wx/settings/{id}")
    public ResponseEntity<Void> deleteSettingInfo(@PathVariable Long id) {

        repository.deleteById(id);
        boolean remains = repository.existsById(id);
        if (!remains) {
            //idが残っていなかったら204を返す
            return ResponseEntity.noContent().build();
        } else {
            //idが残っていたら500を返す
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////
    //settingsにPutでアクセスされたら、送られたidのレコードを更新する
    //return:ResponseEntity<Long>
    //Notes:
    ////////////////////////////////////////////////////////////////////////////////////
    @PutMapping("/api/wx/settings/{id}")
    public ResponseEntity<Long> updateSettingInfo(@PathVariable Long id, @RequestBody SettingSaveRequest dto) {

        //設定名とSuffixModeのnullまたは空チェック
        settingSaveRequestValidator.validateForSave(dto);

        Optional<SettingInfo> exsiting = repository.findById(id);
        //idが存在するかチェック
        if (exsiting.isEmpty()) {
            return  ResponseEntity.notFound().build();
        }
        SettingInfo settingInfo = exsiting.get();
        settingInfo.setName(dto.getSettingName());
        settingInfo.setEndFilePath(dto.getEndfileFolderPath());
        settingInfo.setTextPath(dto.getTxtFolderPath());
        settingInfo.setTempPath(dto.getTempFolderPath());
        settingInfo.setReturnCode(dto.getReturnCode());
        settingInfo.setSuffixMode(dto.getSuffixMode());

        //保存に成功したEntityのidを受け取ってブラウザに返す
        Long updatedId = repository.save(settingInfo).getId();
        return ResponseEntity.ok(updatedId);
    }
}