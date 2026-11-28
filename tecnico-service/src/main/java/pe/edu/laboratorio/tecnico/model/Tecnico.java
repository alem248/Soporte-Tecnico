package pe.edu.laboratorio.tecnico.model;

import jakarta.persistence.*;

@Entity
@Table(name = "tecnicos", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
public class Tecnico {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String nombre;
    @Column(nullable = false, length = 150)
    private String email;
    @Column(nullable = false, length = 80)
    private String especialidad;

    protected Tecnico() {}
    public Tecnico(String nombre, String email, String especialidad) {
        this.nombre = nombre; this.email = email; this.especialidad = especialidad;
    }
    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }
}
