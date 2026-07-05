package accommodation_service.service;

import accommodation_service.dto.AccommodationRequest;
import accommodation_service.dto.AccommodationResponse;
import accommodation_service.entity.Accommodation;
import accommodation_service.repository.AccommodationRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AccommodationService {

    private final AccommodationRepository repository;

    public AccommodationService(AccommodationRepository repository) {
        this.repository = repository;
    }

    public AccommodationResponse create(AccommodationRequest request) {
        Accommodation accommodation = new Accommodation();
        accommodation.setTitle(request.getTitle());
        accommodation.setCity(request.getCity());
        accommodation.setPricePerNight(request.getPricePerNight());
        accommodation.setCapacity(request.getCapacity());

        return AccommodationResponse.from(repository.save(accommodation));
    }

    public List<AccommodationResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(AccommodationResponse::from)
                .toList();
    }

    public AccommodationResponse findById(Long id) {
        Accommodation accommodation = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Acomodação não encontrada: " + id));

        return AccommodationResponse.from(accommodation);
    }
}
