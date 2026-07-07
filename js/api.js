window.API_BASE_URL = "http://127.0.0.1:8080";

window.saveLoginUserId = function (userId) {
    localStorage.setItem("userId", userId);
};

window.getLoginUserId = function () {
    return localStorage.getItem("userId");
};

window.removeLoginUserId = function () {
    localStorage.removeItem("userId");
};

window.isLoggedIn = function () {
    return getAccessToken() !== null;
};

window.saveAccessToken = function (accessToken) {
    localStorage.setItem(
        "accessToken",
        accessToken
    );
};

window.getAccessToken = function () {
    return localStorage.getItem("accessToken");
};

window.removeAccessToken = function () {
    localStorage.removeItem("accessToken");
};

window.getAuthHeaders = function () {
    const accessToken = getAccessToken();

    if (!accessToken) {
        return {};
    }

    return {
        Authorization: `Bearer ${accessToken}`
    };
};

window.logout = function () {
    removeAccessToken();
    removeLoginUserId();
    location.href = "./login.html";
};