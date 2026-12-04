package fr.epsi.donjon_marchand.repository;

import fr.epsi.donjon_marchand.entity.Objet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObjetRepository extends JpaRepository<Objet, Long> {
}