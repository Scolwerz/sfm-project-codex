package hu.unideb.autoszerviz.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "mechanic_profiles")
@Getter
@Setter
@NoArgsConstructor
public class MechanicProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false)
    private User user;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "max_parallel_jobs", nullable = false)
    private Integer maxParallelJobs = 1;
}
