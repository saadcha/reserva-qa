package ma.reservaqa;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
class AdminActionService {
 private final JdbcTemplate db; private final CatalogService catalog; private final BookingService bookings;
 AdminActionService(JdbcTemplate db,CatalogService catalog,BookingService bookings){this.db=db;this.catalog=catalog;this.bookings=bookings;}
 private void log(String actor,String action,long id){
  int inserted=db.update("insert into admin_action_log(actor_id,action,target_id) select id,?,? from app_user where email=? and role='ADMIN' and enabled",action,id,actor);
  if(inserted!=1)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
 }
 private String owner(String sql,long id){return db.query(sql,(r,n)->r.getString(1),id).stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
 @Transactional void archive(String actor,long id){
  String provider=owner("select u.email from service_catalog s join app_user u on u.id=s.provider_id where s.id=?",id);
  catalog.archive(provider,id);log(actor,"SERVICE_ARCHIVED",id);
 }
 @Transactional void reactivate(String actor,long id){
  String provider=owner("select u.email from service_catalog s join app_user u on u.id=s.provider_id where s.id=?",id);
  catalog.reactivate(provider,id);log(actor,"SERVICE_REACTIVATED",id);
 }
 @Transactional void cancel(String actor,long id){
  String client=owner("select u.email from booking b join app_user u on u.id=b.client_id where b.id=?",id);
  bookings.cancel(client,id);log(actor,"BOOKING_CANCELLED",id);
 }
}
