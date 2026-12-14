package cl.allendemotorsport.api.model;

import jakarta.persistence.*;
import java.util.*;
@Entity @Table(name="ordenes")
public class Orden {
 @Id @Column(length=40) public String id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="usuario_id",nullable=false) public Usuario usuario;
 @Column(nullable=false,length=40) public String fecha;
 @Embedded public Cliente cliente;
 @ElementCollection(fetch=FetchType.EAGER) @CollectionTable(name="orden_detalles",joinColumns=@JoinColumn(name="orden_id")) @OrderColumn(name="linea") public List<Item> items=new ArrayList<>();
 @Column(length=70) public String marca,modelo;
 public Integer anio;
 @Column(length=20) public String patente;
 @Column(length=10) public String fechaReserva;
 @Column(length=5) public String horaReserva;
 @Column(length=500) public String problema;
 @Column(length=100,unique=true) public String mpOrderId;
 @Column(length=2000) public String checkoutUrl;
 @Column(length=40) public String estadoPago;
 @Column(length=12) public String ambientePago;
 public long total;
 @Column(nullable=false,length=40) public String estado;
 @Embeddable public static class Cliente {
  @Column(length=100) public String nombre,email,region,comuna;
  @Column(length=300) public String direccion,indicaciones;
  @Column(length=20) public String envio;
 }
 @Embeddable public static class Item {
  @Column(name="producto_id",length=30) public String id;
  @Column(length=100) public String name;
  public int price,quantity;
 }
}
