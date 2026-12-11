package br.edu.pucminas.moedaestudantil.model.entity;

import jakarta.persistence.*;

/**
 * Perfil administrativo (Release 03): unico perfil autorizado a alterar as
 * configuracoes globais do sistema.
 */
@Entity
@Table(name = "administradores")
@PrimaryKeyJoinColumn(name = "usuario_id")
public class Administrador extends Usuario {

    public Administrador() {}
}
