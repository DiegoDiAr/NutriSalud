package pe.edu.upn.nutrisalud.controller;

import jakarta.validation.Valid;
import java.net.URI;
import pe.edu.upn.nutrisalud.dto.JSend;
import pe.edu.upn.nutrisalud.exception.PacienteNoEncontradoException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upn.nutrisalud.entity.Paciente;
import pe.edu.upn.nutrisalud.service.PacienteService;

import java.util.List;

@RestController
@RequestMapping("/api/pacientes")
public class PacienteController {

    private final PacienteService pacienteService;

    public PacienteController(PacienteService pacienteService) {
        this.pacienteService = pacienteService;
    }

    @GetMapping
    public ResponseEntity<JSend<List<Paciente>>> listarPacientes() {
        return ResponseEntity.ok(JSend.success(pacienteService.listarPacientes()));
    }

    @PostMapping
    public ResponseEntity<JSend<Paciente>> registrarPaciente(@Valid @RequestBody Paciente paciente) {
        Paciente pacienteCreado = pacienteService.registrarPaciente(paciente);
        return ResponseEntity.created(URI.create("/api/pacientes/" + pacienteCreado.getId()))
                .body(JSend.success(pacienteCreado));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JSend<Paciente>> buscarPorId(@PathVariable long id) {
        return ResponseEntity.ok(JSend.success(pacienteService.buscarPorId(id)
                .orElseThrow(PacienteNoEncontradoException::new)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<JSend<Paciente>> actualizarPaciente(
            @PathVariable long id,
            @Valid @RequestBody Paciente paciente) {
        return ResponseEntity.ok(JSend.success(pacienteService.actualizarPaciente(id, paciente)
                .orElseThrow(PacienteNoEncontradoException::new)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<JSend<JSend.Message>> eliminarPaciente(@PathVariable long id) {
        if (!pacienteService.eliminarPaciente(id)) {
            throw new PacienteNoEncontradoException();
        }
        // HTTP 200 permite devolver JSend; HTTP 204 no admite cuerpo.
        return ResponseEntity.ok(JSend.success(new JSend.Message("Paciente eliminado")));
    }

    @GetMapping("/dni/{dni}")
    public ResponseEntity<JSend<Paciente>> buscarPorDni(@PathVariable String dni) {
        return ResponseEntity.ok(JSend.success(pacienteService.buscarPorDni(dni)
                .orElseThrow(PacienteNoEncontradoException::new)));
    }

    @GetMapping("/buscar")
    public ResponseEntity<JSend<List<Paciente>>> buscarPorNombre(@RequestParam("nombre") String nombre) {
        return ResponseEntity.ok(JSend.success(pacienteService.buscarPorNombre(nombre)));
    }

    @GetMapping("/hemoglobina-menor-a")
    public ResponseEntity<JSend<List<Paciente>>> buscarPorHemoglobinaMenorA(@RequestParam("valor") Double valor) {
        return ResponseEntity.ok(JSend.success(pacienteService.buscarPorHemoglobinaMenorA(valor)));
    }
}
