<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="contextPath" value="${pageContext.request.contextPath}"/>
<%
    request.setCharacterEncoding("utf-8");
%>
<!DOCTYPE html>
<html lang="en">
    <head>
        <meta charset="utf-8" />
        <meta http-equiv="X-UA-Compatible" content="IE=edge" />
        <meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no" />
        <meta name="description" content="" />
        <meta name="author" content="" />
        <title>Login - SB Admin</title>
        <link href="/css/admin/styles.css" rel="stylesheet" />
        <script src="https://use.fontawesome.com/releases/v6.3.0/js/all.js" crossorigin="anonymous"></script>
    </head>
    <body class="bg-primary">
        <div id="layoutAuthentication">
            <div id="layoutAuthentication_content">
                <main>
                    <div class="container">
                        <div class="row justify-content-center">
                            <div class="col-lg-5">
                                <div class="card shadow-lg border-0 rounded-lg mt-5">
                                    <div class="card-header"><h3 class="text-center font-weight-light my-4">Login</h3></div>
                                    <div class="card-body">
                                        <c:if test="${not empty demoLogin}">
                                        <p class="demo-notice" style="margin:0 0 1.2em;padding:0.8em 1em;border:1px solid #82D3C9;border-radius:12px;background:#EEF9F7;color:#1F5F57;text-align:center;line-height:1.6;font-size:0.95em;">데모 페이지라 아이디와 비밀번호를 미리 넣어 두었습니다. 로그인 버튼만 누르면 바로 들어갈 수 있습니다.</p>
                                        </c:if>
                                        <form name="adminLogin" action="/admin/login" method="post" id="admin-login-form">
                                            <div class="form-floating mb-3">
                                                <input class="form-control" id="inputId" name="adminId" type="text" placeholder="Id" value="${demoLogin.adminId}" />
                                                <label for="inputId">Id</label>
                                            </div>
                                            <div class="form-floating mb-3">
                                                <input class="form-control" id="inputPassword" name=adminPwd type="password" placeholder="Password" value="${demoLogin.adminPassword}" />
                                                <label for="inputPassword">Password</label>
                                            </div>
                                            <div class="cf-turnstile"
                                                 data-sitekey="${turnstileSiteKey}"
                                                 data-theme="auto"
                                                 data-size="flexible"
                                                 data-callback="onTurnstileSuccessAdmin"
                                                 data-error-callback="onTurnstileErrorAdmin"
                                                 data-expired-callback="onTurnstileExpiredAdmin"
                                                 style="margin: 20px 0;">
                                            </div>
                                            <div class="d-flex align-items-center justify-content-between mt-4 mb-0">
                                                <a class="small" href="/admin/joinForm">관리자 가입</a>
                                                <a class="btn btn-primary" > <input type="submit" value="로그인" class="loginBtn" id="admin-login-submit" disabled></a>
                                            </div>
                                        </form>
                                    </div>
                                    <div class="card-footer text-center py-3">
                                        <div class="small"><a href="javascript:history.back();">이전 페이지로 돌아가기</a></div>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </main>
            </div>
            <div id="layoutAuthentication_footer">
                <footer class="py-4 bg-light mt-auto">
                    <div class="container-fluid px-4">
                        <div class="d-flex align-items-center justify-content-between small">
                            <div class="text-muted">Copyright &copy; Your Website 2023</div>
                            <div>
                                <a href="#">Privacy Policy</a>
                                &middot;
                                <a href="#">Terms &amp; Conditions</a>
                            </div>
                        </div>
                    </div>
                </footer>
            </div>
        </div>
        <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.2.3/dist/js/bootstrap.bundle.min.js" crossorigin="anonymous"></script>
        <script src="/js/admin/scripts.js"></script>
        <script type="text/javascript">
            function onTurnstileSuccessAdmin(token) {
                var btn = document.getElementById('admin-login-submit');
                if (btn) btn.disabled = false;
            }
            function onTurnstileErrorAdmin() {
                var btn = document.getElementById('admin-login-submit');
                if (btn) btn.disabled = true;
            }
            function onTurnstileExpiredAdmin() {
                var btn = document.getElementById('admin-login-submit');
                if (btn) btn.disabled = true;
            }
        </script>
        <script src="https://challenges.cloudflare.com/turnstile/v0/api.js" async defer></script>
    </body>
</html>

