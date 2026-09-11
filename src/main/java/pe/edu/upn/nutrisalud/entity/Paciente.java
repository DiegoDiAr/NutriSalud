package pe.edu.upn.nutrisalud.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDate;
import java.time.Period;

@Entity
@NamedQuery(
        name = "Paciente.buscarPorHemoglobinaMenorA",
        query = "SELECT p FROM Paciente p WHERE p.hemoglobina < :valor"
)
@Table(
        name = "pacientes",
        uniqueConstraints = @UniqueConstraint(name = "uk_pacientes_dni", columnNames = "dni")
)
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "dni", nullable = false, length = 20)
    @NotBlank(message = "El DNI es obligatorio")
    @Size(max = 20, message = "El DNI admite hasta 20 caracteres")
    private String dni;

    @Column(name = "nombre", nullable = false, length = 120)
    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 120, message = "El nombre admite hasta 120 caracteres")
    private String nombre;

    @Column(name = "fecha_nacimiento", nullable = false)
    @NotNull(message = "La fecha de nacimiento es obligatoria")
    @PastOrPresent(message = "La fecha de nacimiento no puede ser futura")
    private LocalDate fechaNacimiento;

    @Column(name = "hemoglobina", nullable = false)
    @NotNull(message = "La hemoglobina es obligatoria")
    @DecimalMin(value = "0", inclusive = false, message = "La hemoglobina debe ser mayor que cero")
    @DecimalMax(value = "1.7976931348623157E308", message = "La hemoglobina debe ser finita")
    private Double hemoglobina;

    public Paciente() {
    }

    public Paciente(Long id, String dni, String nombre, LocalDate fechaNacimiento, Double hemoglobina) {
        this.id = id;
        this.dni = dni;
        this.nombre = nombre;
        this.fechaNacimiento = fechaNacimiento;
        this.hemoglobina = hemoglobina;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    @Transient
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public int getEdad() {
        return Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    public Double getHemoglobina() {
        return hemoglobina;
    }

    public void setHemoglobina(Double hemoglobina) {
        this.hemoglobina = hemoglobina;
    }
}
