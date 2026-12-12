package proiect_ispgl.proiect_ispgl.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import proiect_ispgl.proiect_ispgl.Model.ImagineAnimal;
import proiect_ispgl.proiect_ispgl.dto.AnimalPhotoLink;

import java.util.Collection;
import java.util.List;

@Repository
public interface ImagineAnimalRepository extends JpaRepository<ImagineAnimal, Long> {
    List<ImagineAnimal> findByAnimalIdOrderByPositionAscIdAsc(Long animalId);

    @Query("""
            select new proiect_ispgl.proiect_ispgl.dto.AnimalPhotoLink(i.animalId, i.imageUrl)
            from ImagineAnimal i where i.animalId in :animalIds
            order by case when i.isMain = true then 0 else 1 end, i.position, i.id
            """)
    List<AnimalPhotoLink> findOrderedLinks(Collection<Long> animalIds);
}
