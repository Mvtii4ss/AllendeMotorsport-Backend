package cl.allendemotorsport.api.controller;

import cl.allendemotorsport.api.repository.OrdenRepository;
import cl.allendemotorsport.api.service.MercadoPagoService;
import cl.allendemotorsport.api.service.ReservaService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@RestController
@RequestMapping("/api/v1/webhooks/mercadopago")
public class MercadoPagoWebhookController {
    private final OrdenRepository repo;
    private final ReservaService reservas;
    private final MercadoPagoService mp;
    private final String secret;

    public MercadoPagoWebhookController(OrdenRepository repo, ReservaService reservas,
            MercadoPagoService mp, @Value("${MP_WEBHOOK_SECRET:}") String secret) {
        this.repo=repo; this.reservas=reservas; this.mp=mp; this.secret=secret.trim();
        if ("PRODUCCION".equals(mp.ambiente()) && this.secret.isBlank())
            throw new IllegalArgumentException("Configura MP_WEBHOOK_SECRET");
    }

    @PostMapping
    public Map<String, String> recibir(
            @RequestParam(value="data.id", required=false) String id,
            @RequestHeader(value="x-signature", required=false) String signature,
            @RequestHeader(value="x-request-id", required=false) String requestId,
            @RequestBody Map<String,Object> body) {
        if (!firmaValida(secret,id,signature,requestId))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Firma de webhook invalida");
        if (!"order".equals(body.get("type"))) return Map.of("status","ignored");
        if (!(body.get("data") instanceof Map<?,?> data)
                || !(data.get("id") instanceof String orderId)
                || !orderId.equalsIgnoreCase(id))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"ID de orden invalido");
        boolean prueba=orderId.toUpperCase(Locale.ROOT).startsWith("ORDTST");
        if (prueba != "PRUEBA".equals(mp.ambiente())) return Map.of("status","ignored_environment");
        var owners=repo.findReservaAndOwner(orderId.toUpperCase(Locale.ROOT));
        if (owners.isEmpty()) return Map.of("status","ignored_unknown_order");
        var owner=owners.get(0);
        // Se vuelve a consultar la API autenticada; nunca se acredita con el JSON del webhook.
        reservas.verificar((String)owner[0],(String)owner[1]);
        return Map.of("status","ok");
    }

    public static boolean firmaValida(String secret,String id,String signature,String requestId) {
        if (secret==null || secret.isBlank() || id==null || !id.matches("[A-Za-z0-9]{8,100}")
                || signature==null || requestId==null || requestId.isBlank()) return false;
        try {
            String ts=null, v1=null;
            for (String part:signature.split(",")) {
                String[] kv=part.trim().split("=",2);
                if (kv.length!=2) continue;
                if ("ts".equals(kv[0])) ts=kv[1];
                if ("v1".equals(kv[0])) v1=kv[1];
            }
            if (ts==null || !ts.matches("[0-9]{10,16}") || v1==null || !v1.matches("[a-fA-F0-9]{64}")) return false;
            String manifest="id:"+id.toLowerCase(Locale.ROOT)+";request-id:"+requestId+";ts:"+ts+";";
            Mac mac=Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
            return MessageDigest.isEqual(mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)),HexFormat.of().parseHex(v1));
        } catch (Exception e) { return false; }
    }
}
