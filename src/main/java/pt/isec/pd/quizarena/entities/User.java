package pt.isec.pd.quizarena.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false)
    private String course;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role = "STUDENT"; // STUDENT or ADMIN

    @Column(nullable = false)
    private boolean blocked = false;

    public User() {
    }

    public User(String email, String name, String course, String password, String role) {
        this.email = email;
        this.name = name;
        this.course = course;
        this.password = password;
        this.role = role;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCourse() { return course; }
    public void setCourse(String course) { this.course = course; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public boolean isBlocked() { return blocked; }
    public void setBlocked(boolean blocked) { this.blocked = blocked; }
}