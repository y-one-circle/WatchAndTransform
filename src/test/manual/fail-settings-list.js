//実際にDB操作は行われる
//開発者ツールのコンソール上で実行
//AI実装

const originalFetch = window.fetch;

window.fetch = function (input, init) {
const url = new URL(
    input instanceof Request ? input.url : input,
    window.location.href
);
const method = (
    init?.method ??
    (input instanceof Request ? input.method : "GET")
).toUpperCase();

if (url.pathname === "/api/wx/settings" && method === "GET") {
    console.warn("テスト：設定一覧の取得を意図的に失敗させました");
return Promise.reject(new TypeError("テスト用の通信エラー"));
    }

    return originalFetch.call(this, input, init);
};