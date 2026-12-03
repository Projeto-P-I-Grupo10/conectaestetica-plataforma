package school.sptech.cursos.controller;

import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import school.sptech.cursos.dto.curso.CursoRequest;
import school.sptech.cursos.dto.curso.CursoResponse;
import school.sptech.cursos.service.CursoService;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/cursos")
@CrossOrigin(origins = "*")
public class CursoController {

    public final CursoService service;

    public CursoController(CursoService service) {
        this.service = service;
    }
    @GetMapping
    public ResponseEntity<Page<CursoResponse>> listarCursos(@ParameterObject Pageable pageable)
    {
        Page<CursoResponse> cursos = this.service.listarCursos(pageable);
        if(cursos.isEmpty()){
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        }
        return ResponseEntity.status(HttpStatus.OK).body(cursos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CursoResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<CursoResponse> criarCurso(@RequestBody @Valid CursoRequest request) {
        CursoResponse curso = this.service.adicionarCurso(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(curso);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<CursoResponse> atualizarAreaCurso(@RequestBody @Valid CursoRequest request,@PathVariable Long id)
    {
        CursoResponse area = this.service.atualizarCurso(request,id);
        return ResponseEntity.status(HttpStatus.OK).body(area);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
    public ResponseEntity<Void> apagarCurso(@PathVariable Long id)
    {
        this.service.removerCurso(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

}
