package pt.isec.pd.quizarena;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pt.isec.pd.quizarena.entities.Subject;
import pt.isec.pd.quizarena.entities.User;
import pt.isec.pd.quizarena.repositories.SubjectRepository;
import pt.isec.pd.quizarena.repositories.UserRepository;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // demo default; set ADMIN_PASSWORD for anything that other people can reach
    @Value("${admin.password}")
    private String adminPassword;

    @Autowired
    public DataInitializer(SubjectRepository subjectRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder) {
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (subjectRepository.count() == 0) {
            subjectRepository.saveAll(List.of(
                    new Subject("Programação Distribuída", "LEI", 3),
                    new Subject("Estruturas de Dados", "LEI", 2),
                    new Subject("Programação Web", "LEI", 2),
                    new Subject("Bases de Dados", "LEI", 2),
                    new Subject("Sistemas Operativos", "LEI", 2),
                    new Subject("Gestão de Projetos de Software", "LEI", 3)
            ));
        }

        if (!userRepository.existsByEmail("admin@isec.pt")) {
            userRepository.save(new User(
                    "admin@isec.pt",
                    "Administrador ISEC",
                    "LEI",
                    passwordEncoder.encode(adminPassword),
                    "ADMIN"
            ));
        }
    }
}
