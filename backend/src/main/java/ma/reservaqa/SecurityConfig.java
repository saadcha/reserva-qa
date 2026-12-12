package ma.reservaqa;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean UserDetailsService users(JdbcTemplate db){return email->db.query("select email,password_hash,role from app_user where email=?",(rs,n)->User.withUsername(rs.getString(1)).password(rs.getString(2)).roles(rs.getString(3)).build(),email).stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Compte inconnu"));}
 @Bean SecurityFilterChain chain(HttpSecurity http) throws Exception {
  http.csrf(c->c.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
   .authorizeHttpRequests(a->a.requestMatchers("/api/health","/api/csrf","/api/auth/login","/api/services","/api/services/*/availability","/api/services/*/slots").permitAll().requestMatchers("/api/provider/**").hasRole("PROVIDER").requestMatchers("/api/bookings/**").hasRole("CLIENT").anyRequest().authenticated())
   .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.sendError(HttpStatus.UNAUTHORIZED.value())).accessDeniedHandler((req,res,ex)->res.sendError(403)))
   .formLogin(f->f.loginProcessingUrl("/api/auth/login").successHandler((req,res,a)->res.setStatus(204)).failureHandler((req,res,e)->res.sendError(401)))
   .logout(l->l.logoutUrl("/api/auth/logout").logoutSuccessHandler((req,res,a)->res.setStatus(204)));
  return http.build();
 }
}
