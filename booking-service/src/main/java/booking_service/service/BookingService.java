package booking_service.service;

import booking_service.client.AccommodationClient;
import booking_service.client.UserClient;
import booking_service.client.dto.AccommodationResponse;
import booking_service.client.dto.UserResponse;
import booking_service.dto.BookingRequest;
import booking_service.dto.BookingResponse;
import booking_service.entity.Booking;
import booking_service.entity.BookingStatus;
import booking_service.event.BookingEventPublisher;
import booking_service.event.ReservaCanceladaEvent;
import booking_service.event.ReservaPagamentoEvent;
import booking_service.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
public class BookingService {

    private final BookingRepository repository;
    private final BookingEventPublisher eventPublisher;
    private final UserClient userClient;
    private final AccommodationClient accommodationClient;

    public BookingService(BookingRepository repository, BookingEventPublisher eventPublisher,
                           UserClient userClient, AccommodationClient accommodationClient) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.userClient = userClient;
        this.accommodationClient = accommodationClient;
    }

    /**
     * SERIALIZABLE reduz (mas não elimina 100%, principalmente no H2) a janela
     * de corrida em que duas reservas para a mesma acomodação/data passariam
     * pela checagem de sobreposição (findOverlapping) ao mesmo tempo, antes de
     * qualquer uma ter salvo — o que causaria overbooking. O banco fica
     * responsável por rejeitar transações concorrentes conflitantes.
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public BookingResponse create(BookingRequest request) {
        Booking booking = new Booking();
        booking.setUserId(request.getUserId());
        booking.setPropertyId(request.getPropertyId());
        booking.setCheckIn(request.getCheckIn());
        booking.setCheckOut(request.getCheckOut());
        booking.setTotalAmount(BigDecimal.ZERO);
        booking.setCreatedAt(LocalDateTime.now());

        // Cada validação abaixo segue o mesmo padrão: em vez de lançar exceção,
        // a reserva é salva com status FAILED e uma mensagem explicando o motivo.
        // Isso mantém um histórico completo (inclusive tentativas que falharam)
        // e evita ter que mapear um exception handler pra cada regra de negócio.

        Optional<UserResponse> userOptional = userClient.findUserById(request.getUserId());
        if (userOptional.isEmpty()) {
            booking.setStatus(BookingStatus.FAILED);
            booking.setMessage("Usuário não encontrado ou user-service indisponível");
            return BookingResponse.from(repository.save(booking));
        }

        Optional<AccommodationResponse> accommodationOptional = accommodationClient.findAccommodationById(request.getPropertyId());
        if (accommodationOptional.isEmpty()) {
            booking.setStatus(BookingStatus.FAILED);
            booking.setMessage("Acomodação não encontrada ou accommodation-service indisponível");
            return BookingResponse.from(repository.save(booking));
        }

        long nights = ChronoUnit.DAYS.between(request.getCheckIn(), request.getCheckOut());
        if (nights <= 0) {
            booking.setStatus(BookingStatus.FAILED);
            booking.setMessage("Data de check-out deve ser posterior à data de check-in");
            return BookingResponse.from(repository.save(booking));
        }

        // Overbooking: busca reservas CREATED/CONFIRMED da mesma acomodação cujo
        // período se cruza com o pedido (ver BookingRepository.findOverlapping).
        List<Booking> overlapping = repository.findOverlapping(
                request.getPropertyId(),
                List.of(BookingStatus.CREATED, BookingStatus.CONFIRMED),
                request.getCheckIn(),
                request.getCheckOut()
        );
        if (!overlapping.isEmpty()) {
            booking.setStatus(BookingStatus.FAILED);
            booking.setMessage("Acomodação já reservada nesse período");
            return BookingResponse.from(repository.save(booking));
        }

        UserResponse user = userOptional.get();
        AccommodationResponse accommodation = accommodationOptional.get();

        booking.setGuestName(user.getName());
        booking.setTotalAmount(accommodation.getPricePerNight().multiply(BigDecimal.valueOf(nights)));
        booking.setStatus(BookingStatus.CREATED);
        booking.setMessage("Reserva criada, aguardando pagamento");

        Booking saved = repository.save(booking);

        // A partir daqui a reserva segue assíncrona: este evento é o gatilho que
        // o payment-service escuta pra decidir aprovar ou recusar o pagamento.
        eventPublisher.publishReservaPagamento(new ReservaPagamentoEvent(
                saved.getId(),
                saved.getPropertyId(),
                saved.getGuestName(),
                saved.getTotalAmount(),
                saved.getCreatedAt()
        ));

        return BookingResponse.from(saved);
    }

    public List<BookingResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(BookingResponse::from)
                .toList();
    }

    public BookingResponse findById(Long id) {
        Booking booking = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reserva não encontrada: " + id));

        return BookingResponse.from(booking);
    }

    public BookingResponse cancel(Long id) {
        Booking booking = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reserva não encontrada: " + id));

        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new IllegalStateException("Só é possível cancelar reservas CONFIRMED. Status atual: " + booking.getStatus());
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setMessage("Reserva cancelada pelo hóspede");
        Booking saved = repository.save(booking);

        eventPublisher.publishReservaCancelada(new ReservaCanceladaEvent(saved.getId(), "Cancelamento solicitado pelo hóspede"));

        return BookingResponse.from(saved);
    }
}
