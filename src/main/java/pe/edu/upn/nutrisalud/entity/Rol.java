package pe.edu.upn.nutrisalud.entity;

public enum Rol {
    PERSONAL_SALUD, CIUDADANO;

    public String authority() {
        return "ROLE_" + name();
    }
}
