package ma.reservaqa;
import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
class SecurityConfig {
 static class VersionedUser extends User {
  final long version;
  VersionedUser(String email,String hash,String role,boolean enabled,long version){super(email,hash,enabled,true,true,true,java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_"+role)));this.version=version;}
 }
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
 @Bean UserDetailsService users(JdbcTemplate db){return email->db.query("select email,password_hash,role,enabled,auth_version from app_user where email=?",(rs,n)->new VersionedUser(rs.getString(1),rs.getString(2),rs.getString(3),rs.getBoolean(4),rs.getLong(5)),email.strip().toLowerCase(java.util.Locale.ROOT)).stream().findFirst().orElseThrow(()->new UsernameNotFoundException("Compte inconnu"));}
 @Bean SecurityFilterChain chain(HttpSecurity http,JdbcTemplate db) throws Exception {
  var checkVersion=new OncePerRequestFilter(){@Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
   var auth=SecurityContextHolder.getContext().getAuthentication();
   if(auth!=null&&auth.getPrincipal() instanceof VersionedUser user){
    boolean valid=Boolean.TRUE.equals(db.queryForObject("select exists(select 1 from app_user where email=? and enabled and auth_version=?)",Boolean.class,user.getUsername(),user.version));
    if(!valid){SecurityContextHolder.clearContext();var session=req.getSession(false);if(session!=null)session.invalidate();res.sendError(401);return;}
   }
   chain.doFilter(req,res);
  }};
  http.csrf(c->c.csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
   .authorizeHttpRequests(a->a.requestMatchers("/error","/api/health","/api/csrf","/api/auth/login","/api/auth/register","/api/auth/reset-request","/api/auth/reset","/api/services","/api/services/*/availability","/api/services/*/slots").permitAll().requestMatchers(org.springframework.http.HttpMethod.GET,"/api/catalog/**").permitAll().requestMatchers("/api/admin/**").hasRole("ADMIN").requestMatchers("/api/provider/**").hasRole("PROVIDER").requestMatchers("/api/bookings/**").hasRole("CLIENT").anyRequest().authenticated())
   .addFilterBefore(checkVersion,AuthorizationFilter.class)
   .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.sendError(HttpStatus.UNAUTHORIZED.value())).accessDeniedHandler((req,res,ex)->res.sendError(403)))
   .formLogin(f->f.loginProcessingUrl("/api/auth/login").successHandler((req,res,a)->res.setStatus(204)).failureHandler((req,res,e)->res.sendError(401)))
   .logout(l->l.logoutUrl("/api/auth/logout").logoutSuccessHandler((req,res,a)->res.setStatus(204)));
  return http.build();
 }
}
