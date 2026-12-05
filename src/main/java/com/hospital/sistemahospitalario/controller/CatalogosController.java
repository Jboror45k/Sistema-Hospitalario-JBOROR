
package com.hospital.sistemahospitalario.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * =========================================================
 * CU-14 - MENÚ DE MANTENIMIENTO DE CATÁLOGOS
 * =========================================================
 */
@Controller
@RequestMapping("/admin/catalogos")
public class CatalogosController {

    @GetMapping
    public String mostrarMenu() {
        return "admin/catalogos/index";
    }
}
