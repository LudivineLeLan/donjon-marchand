package fr.epsi.donjon_marchand.config;

import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.repository.ObjetRepository;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogueDataInitializer {

    @Bean
    ApplicationRunner initialiserCatalogue(ObjetRepository objetRepository) {
        return args -> {
            if (objetRepository.count() > 0) {
                return;
            }

            objetRepository.saveAll(List.of(
                    creerObjet("Potion de soin", "Rend 20 points de vie.", 12.5, 15),
                    creerObjet("Potion de mana", "Restaure une partie de l'énergie magique.", 15.0, 10),
                    creerObjet("Épée rouillée", "Une lame usée, mais encore utile.", 25.0, 5),
                    creerObjet("Bouclier en chêne", "Protège des coups les moins puissants.", 32.0, 4),
                    creerObjet("Corde d'escalade", "Une corde solide de 15 mètres.", 8.0, 12),
                    creerObjet("Torche", "Éclaire les couloirs sombres du donjon.", 3.5, 20),
                    creerObjet("Amulette de chance", "Un porte-bonheur trouvé dans une crypte.", 45.0, 0)
            ));
        };
    }

    private Objet creerObjet(String nom, String description, double prix, int quantiteStock) {
        Objet objet = new Objet();
        objet.setNom(nom);
        objet.setDescription(description);
        objet.setPrix(prix);
        objet.setQuantiteStock(quantiteStock);
        return objet;
    }
}
