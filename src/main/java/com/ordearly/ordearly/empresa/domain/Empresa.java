package com.ordearly.ordearly.empresa.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "empresas")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Empresa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false)
    private boolean activa = true;

    /** La empresa que administra Ordearly y puede invitar a otros negocios. */
    @Column(nullable = false)
    private boolean plataforma;

    public Empresa(String nombre, boolean plataforma) {
        this.nombre = nombre.trim();
        this.plataforma = plataforma;
    }
}
