package com.example.programmingcontests.security;

import org.springframework.boot.security.autoconfigure.web.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;

@Configuration
public class SecurityConfig {
    /** ログインに成功した利用者の行き先を入れる、セッションの属性の名前。メールの認証 URL を開いたときに入る */
    public static final String LOGIN_DESTINATION = "loginDestination";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // URL ごとに、誰が開けるかを決める（上から順に当てはめ、最初に当てはまったものを使う）
                .authorizeHttpRequests(auth -> auth
                        // 静的ファイル（/css/**、/js/**、/images/** など）は、未ログインでも誰でも読める
                        .requestMatchers(PathRequest.toStaticResources().atCommonLocations()).permitAll()
                        // ログイン、新規登録、パスワードリセット、メールの認証 URL、エラー画面は、未ログインでも開ける
                        .requestMatchers("/login", "/signup/**", "/password/reset/**", "/email-verification", "/error").permitAll()
                        // ユーザー管理（画面と API）は管理者だけ
                        .requestMatchers("/admin/users/**", "/api/admin/users/**").hasRole("ADMIN")
                        // 大会の結果の公開は大会運営だけ
                        .requestMatchers(HttpMethod.POST, "/admin/tournaments/*/results/publish").hasRole("ORGANIZER")
                        // それ以外の運営側の画面と API は、大会運営と管理者
                        .requestMatchers("/admin/**", "/api/admin/**").hasAnyRole("ORGANIZER", "ADMIN")
                        // 履歴、パスワード変更、設定は、ログイン中なら誰でも（共通の画面）
                        .requestMatchers("/history/**", "/password/change", "/settings").authenticated()
                        // 残りの URL（利用者側の画面と API）は、利用者だけ
                        .anyRequest().hasRole("USER"))
                // CSRF 対策（POST などにトークンが必要）。トークンはセッションに保存する
                .csrf(csrf -> csrf
                        // トークンの保存先をセッションにする（既定と同じだが、わかるように明示する）
                        .csrfTokenRepository(new HttpSessionCsrfTokenRepository()))
                // フォームでのログイン
                .formLogin(form -> form
                        // ログイン画面の URL（GET /login を LoginController が表示する）
                        .loginPage("/login")
                        // ログインフォームの送信先（POST /login は Spring Security が受け取って照合する）
                        .loginProcessingUrl("/login")
                        // メールアドレスの入力欄の name 属性（既定の username の代わりに mail を使う）
                        .usernameParameter("mail")
                        // ログインに成功したら、利用者は /top、大会運営と管理者は /admin/menu へ移動する。
                        // メールの認証 URL から来た利用者は、その大会の詳細へ1回だけ移動する
                        .successHandler((req, res, authentication) -> {
                            boolean isUser = authentication.getAuthorities().stream()
                                    .anyMatch(a -> "ROLE_USER".equals(a.getAuthority()));
                            Object destination = req.getSession().getAttribute(LOGIN_DESTINATION);
                            req.getSession().removeAttribute(LOGIN_DESTINATION);
                            String userPath = destination == null ? "/top" : (String) destination;
                            String path = isUser ? userPath : "/admin/menu";
                            res.sendRedirect(req.getContextPath() + path);
                        })
                        // ログインに失敗したら、エラーの文言を出すために /login?error へ戻す
                        .failureUrl("/login?error")
                        // ログイン画面と送信先は、未ログインでも使える
                        .permitAll())
                // ログアウト
                .logout(logout -> logout
                        // ログアウトの送信先（POST /logout。セッションは Spring Security が破棄する）
                        .logoutUrl("/logout")
                        // ログアウトしたら、文言を出すために /login?logout へ移動する
                        .logoutSuccessUrl("/login?logout")
                        // ログアウトは誰でも呼べる
                        .permitAll())
                // 未ログインで保護された URL を開いたときの返し方
                .exceptionHandling(ex -> ex
                        // API（/api/**）は、ログイン画面へのリダイレクトではなく 401 を返す（JavaScript がログイン画面の HTML を受け取らないように）
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                PathPatternRequestMatcher.withDefaults().matcher("/api/**"))
                        // それ以外の URL は、ログイン画面（/login）へリダイレクトする
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/login"),
                                AnyRequestMatcher.INSTANCE));
        return http.build();
    }

    // パスワードのハッシュ化と照合に bcrypt を使う
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
