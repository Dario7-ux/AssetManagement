package org.example.assets.infraestructure.config;

import org.example.assets.application.ports.out.*;
import org.example.assets.application.services.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class BeanConfig {

    @Bean
    public ActivoService activoService(
            ActivoRepositoryPort activoRepositoryPort,
            AsignacionRepositoryPort asignacionRepositoryPort,
            MantenimientoRepositoryPort mantenimientoRepositoryPort,
            CategoriaRepositoryPort categoriaRepositoryPort,
            TipoCambioPort tipoCambioPort,
            DepartamentoRepositoryPort departamentoRepositoryPort) {
        return new ActivoService(
                activoRepositoryPort,
                asignacionRepositoryPort,
                mantenimientoRepositoryPort,
                categoriaRepositoryPort,
                tipoCambioPort,
                departamentoRepositoryPort
        );
    }

    @Bean
    public DepreciacionService depreciacionService(ActivoRepositoryPort activoRepositoryPort) {
        return new DepreciacionService(activoRepositoryPort, Clock.systemDefaultZone());
    }

    @Bean
    public AsignacionService asignacionService(
            AsignacionRepositoryPort asignacionRepositoryPort,
            ActivoRepositoryPort activoRepositoryPort,
            EmpleadoOut empleadoOut,
            UsuarioOut usuarioOut,
            MantenimientoRepositoryPort mantenimientoRepositoryPort,
            NotificacionPort notificacionPort,
            DepartamentoRepositoryPort departamentoRepositoryPort) {
        return new AsignacionService(
                asignacionRepositoryPort,
                activoRepositoryPort,
                empleadoOut,
                usuarioOut,
                mantenimientoRepositoryPort,
                notificacionPort,
                departamentoRepositoryPort
        );
    }

    @Bean
    public DepartamentoService departamentoService(DepartamentoRepositoryPort departamentoRepositoryPort,
                                                    EmpleadoOut empleadoOut) {
        return new DepartamentoService(departamentoRepositoryPort, empleadoOut);
    }

    @Bean
    public CategoriaService categoriaService(CategoriaRepositoryPort categoriaRepositoryPort,
                                              ActivoRepositoryPort activoRepositoryPort) {
        return new CategoriaService(categoriaRepositoryPort, activoRepositoryPort);
    }

    @Bean
    public UsuarioService usuarioService(UsuarioOut usuarioOut, PasswordOut passwordOut,
                                         EmpleadoOut empleadoOut, AsignacionRepositoryPort asignaciones,
                                         MantenimientoRepositoryPort mantenimientos) {
        return new UsuarioService(usuarioOut, passwordOut, empleadoOut, asignaciones, mantenimientos);
    }

    @Bean
    public EmpleadoService empleadoService(EmpleadoOut empleados, DepartamentoRepositoryPort departamentos,
                                           UsuarioOut usuarios, AsignacionRepositoryPort asignaciones,
                                           MantenimientoRepositoryPort mantenimientos) {
        return new EmpleadoService(empleados, departamentos, usuarios, asignaciones, mantenimientos);
    }

    @Bean
    public MantenimientoService mantenimientoService(MantenimientoRepositoryPort mantenimientos,
                                                       ActivoRepositoryPort activos, EmpleadoOut empleados,
                                                       UsuarioOut usuarios, AsignacionRepositoryPort asignaciones) {
        return new MantenimientoService(mantenimientos, activos, empleados, usuarios, asignaciones);
    }
}
