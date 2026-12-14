package cl.allendemotorsport.api.service;

import cl.allendemotorsport.api.model.Orden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;

@Service
public class MercadoPagoService {
 private final RestClient client;
 private final String token, ambiente, returnUrl;
 public MercadoPagoService(@Value("${app.mp-access-token}") String token,
  @Value("${MP_AMBIENTE:PRUEBA}") String ambiente,@Value("${MP_RETURN_URL:}") String returnUrl,
  @Value("${app.cookie-secure}") boolean cookieSecure,@Value("${app.demo-password}") String demoPassword,
  @Value("${app.jwt-secret}") String jwtSecret){
  this.token=token.trim();this.ambiente=ambiente.trim().toUpperCase(Locale.ROOT);this.returnUrl=returnUrl.trim();
  if(!Set.of("PRUEBA","PRODUCCION").contains(this.ambiente))throw new IllegalArgumentException("MP_AMBIENTE invalido");
  if(!this.returnUrl.isBlank()){var uri=java.net.URI.create(this.returnUrl);if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null)throw new IllegalArgumentException("MP_RETURN_URL requiere HTTPS");}
  if("PRODUCCION".equals(this.ambiente)&&(this.token.isBlank()||this.returnUrl.isBlank()||!cookieSecure||!demoPassword.isBlank()||jwtSecret.length()<32))throw new IllegalArgumentException("Produccion requiere token, HTTPS, cookies seguras, JWT_SECRET y cuentas DEMO deshabilitadas");
  var factory=new SimpleClientHttpRequestFactory();factory.setConnectTimeout(10000);factory.setReadTimeout(20000);
  this.client=RestClient.builder().baseUrl("https://api.mercadopago.com").requestFactory(factory).build();
 }
 public String ambiente(){return ambiente;}
 public void validarAmbiente(Orden o){if(!ambiente.equals(o.ambientePago))throw new ResponseStatusException(HttpStatus.CONFLICT,"La reserva pertenece a otro ambiente de pago");}
 private void check(){if(token.isBlank())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Configura MP_ACCESS_TOKEN en el backend");}
 public Map<?,?> crear(Orden o){
  check();validarAmbiente(o);
  var items=o.items.stream().map(i->Map.of("title",i.name,"unit_price",Integer.toString(i.price),"quantity",i.quantity)).toList();
  Map<String,Object> body=new LinkedHashMap<>();
  body.put("type","online");body.put("processing_mode","manual");body.put("total_amount",Long.toString(o.total));body.put("external_reference",o.id);body.put("description","Reserva AllendeMotorsport");body.put("items",items);
  if(!returnUrl.isBlank())body.put("config",Map.of("online",Map.of("success_url",returnUrl,"failure_url",returnUrl,"pending_url",returnUrl,"auto_return","all")));
  try{return client.post().uri("/v1/orders").headers(h->h.setBearerAuth(token)).header("X-Idempotency-Key",o.id).body(body).retrieve().body(Map.class);}
  catch(RestClientResponseException e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Mercado Pago rechazó la creación (HTTP "+e.getStatusCode().value()+"). Revisa las credenciales y la API Orders.");}
  catch(RestClientException e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"No se pudo contactar a Mercado Pago. Reintenta esta misma reserva.");}
 }
 public Map<?,?> consultar(String id){
  check();try{return client.get().uri("/v1/orders/{id}",id).headers(h->h.setBearerAuth(token)).retrieve().body(Map.class);}
  catch(RestClientException e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"No se pudo verificar el pago con Mercado Pago.");}
 }
 // Cancelación remota: el proveedor decide atómicamente si la orden aún admite cancelación.
 public void cancelar(Orden o){
  check();validarAmbiente(o);
  try{client.post().uri("/v1/orders/{id}/cancel",o.mpOrderId).headers(h->h.setBearerAuth(token))
    .header("X-Idempotency-Key",UUID.nameUUIDFromBytes(("cancelar:"+o.id).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString())
    .retrieve().toBodilessEntity();}
  catch(RestClientResponseException e){throw new ResponseStatusException(HttpStatus.CONFLICT,"Mercado Pago no confirmó la cancelación. Verifica el estado antes de reintentar.");}
  catch(RestClientException e){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"No se pudo confirmar la cancelación. Verifica el estado antes de reintentar.");}
 }
 public static boolean montoIgual(Object valor,long total){try{return new BigDecimal(String.valueOf(valor)).compareTo(BigDecimal.valueOf(total))==0;}catch(NumberFormatException e){return false;}}
 public static boolean acreditado(Map<?,?> r,Orden o){return r!=null && Objects.equals(o.mpOrderId,r.get("id")) && Objects.equals(o.id,r.get("external_reference")) && "CLP".equals(r.get("currency")) && "processed".equals(r.get("status")) && "accredited".equals(r.get("status_detail")) && montoIgual(r.get("total_amount"),o.total) && montoIgual(r.get("total_paid_amount"),o.total);}
}
