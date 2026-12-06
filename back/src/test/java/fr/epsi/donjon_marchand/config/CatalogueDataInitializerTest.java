package fr.epsi.donjon_marchand.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import fr.epsi.donjon_marchand.entity.Objet;
import fr.epsi.donjon_marchand.repository.ObjetRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

class CatalogueDataInitializerTest {

    private final ObjetRepository objetRepository = org.mockito.Mockito.mock(ObjetRepository.class);
    private final CatalogueDataInitializer initializer = new CatalogueDataInitializer();

    @Test
    void initialiseCatalogueAvecDesObjetsUniquementQuandIlEstVide() throws Exception {
        when(objetRepository.count()).thenReturn(0L);

        initializer.initialiserCatalogue(objetRepository)
                .run(new DefaultApplicationArguments(new String[0]));

        var objets = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(objetRepository).saveAll(objets.capture());
        assertEquals(7, objets.getValue().size());
        assertEquals("Potion de soin", ((Objet) objets.getValue().get(0)).getNom());
    }

    @Test
    void conserveLeCatalogueDejaPresent() throws Exception {
        when(objetRepository.count()).thenReturn(1L);

        initializer.initialiserCatalogue(objetRepository)
                .run(new DefaultApplicationArguments(new String[0]));

        verify(objetRepository, never()).saveAll(org.mockito.ArgumentMatchers.any());
    }
}
