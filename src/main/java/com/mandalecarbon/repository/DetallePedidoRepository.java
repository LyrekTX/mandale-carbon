package com.mandalecarbon.repository;
import com.mandalecarbon.model.DetallePedido;
import org.springframework.data.jpa.repository.JpaRepository;
public interface DetallePedidoRepository extends JpaRepository<DetallePedido,Integer>{
 boolean existsByProducto_Id(Integer productoId);
}
