package org.example.assets.application.services;

import org.example.assets.application.ports.in.CategoriaUseCase;
import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.application.ports.out.CategoriaRepositoryPort;
import org.example.assets.domain.exception.CategoriaNoEncontradaException;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Categoria;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class CategoriaService implements CategoriaUseCase {
    private final CategoriaRepositoryPort categorias;
    private final ActivoRepositoryPort activos;

    public CategoriaService(CategoriaRepositoryPort categorias, ActivoRepositoryPort activos) {
        this.categorias = categorias;
        this.activos = activos;
    }

    @Override
    public Categoria registrar(Categoria categoria) {
        validar(categoria);
        validarUnicos(categoria, null);
        return categorias.guardar(categoria);
    }

    @Override
    public Categoria actualizar(Long id, Categoria cambios) {
        Categoria anterior = buscarPorId(id);
        validar(cambios);
        validarUnicos(cambios, id);
        cambios.setId(id);
        cambios.setCreado(anterior.getCreado());
        return categorias.guardar(cambios);
    }

    private void validar(Categoria categoria) {
        if (categoria == null) throw new DatoInvalidoException("La categoría es obligatoria");
        categoria.validar();
    }

    private void validarUnicos(Categoria categoria, Long id) {
        categorias.buscarPorCodigo(categoria.getCodigo().trim())
                .filter(c -> !c.getId().equals(id))
                .ifPresent(c -> { throw new ReglaNegocioException("El código de categoría ya está registrado"); });
        categorias.buscarPorNombre(categoria.getNombre().trim())
                .filter(c -> !c.getId().equals(id))
                .ifPresent(c -> { throw new ReglaNegocioException("El nombre de categoría ya está registrado"); });
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscarPorId(id);
        categoria.validarEliminacion(activos.existePorCategoriaId(id));
        categorias.eliminar(id);
    }

    @Override
    public Categoria buscarPorId(Long id) {
        if (id == null) throw new DatoInvalidoException("El id de la categoría es obligatorio");
        return categorias.buscarPorId(id)
                .orElseThrow(() -> new CategoriaNoEncontradaException("Categoría con id " + id + " no encontrada"));
    }

    @Override
    public List<Categoria> listarTodas() {
        return categorias.listarTodas();
    }
}
