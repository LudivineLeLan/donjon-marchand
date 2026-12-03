package fr.epsi.donjon_marchand.controller;

import fr.epsi.donjon_marchand.dto.ObjetDTO;
import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.service.ObjetService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/objets")
public class ObjetController {

    private final ObjetService objetService;

    public ObjetController(ObjetService objetService) {
        this.objetService = objetService;
    }

    @GetMapping
    public List<ObjetDTO> lister() {
        return objetService.listerCatalogue().stream().map(this::versDTO).toList();
    }

    @GetMapping("/{id}")
    public ObjetDTO trouver(@PathVariable Long id) {
        return versDTO(objetService.trouverParId(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObjetDTO creer(@Valid @RequestBody ObjetDTO dto) {
        return versDTO(objetService.creer(versEntite(dto)));
    }

    @PutMapping("/{id}")
    public ObjetDTO modifier(@PathVariable Long id, @Valid @RequestBody ObjetDTO dto) {
        return versDTO(objetService.modifier(id, versEntite(dto)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        objetService.supprimer(id);
    }

    private ObjetDTO versDTO(Objet objet) {
        return new ObjetDTO(objet.getId(), objet.getNom(),
                objet.getDescription(), objet.getPrix(), objet.getQuantiteStock());
    }

    private Objet versEntite(ObjetDTO dto) {
        Objet objet = new Objet();
        objet.setNom(dto.nom());
        objet.setDescription(dto.description());
        objet.setPrix(dto.prix());
        objet.setQuantiteStock(dto.quantiteStock());
        return objet;
    }
}