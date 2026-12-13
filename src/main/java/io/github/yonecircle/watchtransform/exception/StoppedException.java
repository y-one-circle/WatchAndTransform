package io.github.yonecircle.watchtransform.exception;

//ユーザストップ例外クラス
//RuntimeExceptionクラス（非checked例外クラスを継承）
public class StoppedException extends RuntimeException {
    ////////////////////////////////////////////////////////////////////////////////////
    //メッセージを格納する
    //return:無し
    //Note:ユーザが停止させた例外
    //監視処理が終わり、必要な後片付けと実行中の管理情報の整理が済んだことを表す
    ////////////////////////////////////////////////////////////////////////////////////
    public StoppedException(String message) {
        super(message);
    } 
}
