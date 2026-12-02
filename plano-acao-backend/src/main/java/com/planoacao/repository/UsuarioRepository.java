package com.planoacao.repository;

import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.PerfilUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {
    Optional<Usuario> findByEmailAndAtivoTrue(String email);
    Optional<Usuario> findByIdAndAtivoTrue(UUID id);
    boolean existsByEmail(String email);
    boolean existsByPerfil(PerfilUsuario perfil);
    long countByPerfilAndAtivoTrue(PerfilUsuario perfil);
    List<Usuario> findByAtivoTrueOrderByNomeAsc();
    List<Usuario> findAllByOrderByAtivoDescNomeAsc();
}
