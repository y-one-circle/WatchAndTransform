package io.github.yonecircle.watchtransform;

import org.springframework.stereotype.Component;

////////////////////////////////////////////////////////////////////////////////////
//非同期処理内のステータスとエラー内容を一元管理
////////////////////////////////////////////////////////////////////////////////////
@Component
public class StatusHolder {
    
    private volatile StatusSnapshot statusSnapshot = new StatusSnapshot
        (WXStatus.WAITING, null, null);

    private volatile Thread currentThread = null;

    
    //ステータス、エラーメッセージ、エラー原因詳細getter
    public StatusSnapshot getSnapshot() {
        return this.statusSnapshot;
    }

    //ステータス、エラーメッセージ、エラー原因詳細setter
    public void setSnapshot(StatusSnapshot statusSnapshot) {
        this.statusSnapshot = statusSnapshot;
    }

    //スレッドgetter, setter
    //synchronizedによる排他制御
    public synchronized Thread getThread() {
        return this.currentThread;
    }
    public synchronized void setThread(Thread thread) {
        this.currentThread = thread;
    }

    public synchronized void requestInterrupt() {
        //実行を開始していなかったら停止できないことを伝える
        if (statusSnapshot.status() == WXStatus.WAITING) {
        
        //開始受付済みだがスレッド未登録だったら停止要求を記録する
        } else if (currentThread != null) {
            
        //監視中だったら停止要求を記録してから interrupt() を送る
        } else if (statusSnapshot.status() == WXStatus.WATCHING) {

        //すでに停止要求済みだったら重複して割り込まず停止中として扱う
        } else if () {

        //変換中だったら停止できないことを伝える
        } else if (statusSnapshot.status() == WXStatus.PROCESSING) {

        }
    }
}
