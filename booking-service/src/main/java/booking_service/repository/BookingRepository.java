package booking_service.repository;

import booking_service.entity.Booking;
import booking_service.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Duas datas se cruzam quando o início de uma é antes do fim da outra E
     * vice-versa (checkIn < checkOut do outro E checkOut > checkIn do outro).
     * Reservas que só se encostam (uma faz check-out no mesmo dia que a outra
     * faz check-in) NÃO contam como sobreposição — é o padrão usado em
     * hotelaria/Airbnb de verdade.
     */
    @Query("SELECT b FROM Booking b WHERE b.propertyId = :propertyId " +
            "AND b.status IN :statuses " +
            "AND b.checkIn < :checkOut AND b.checkOut > :checkIn")
    List<Booking> findOverlapping(@Param("propertyId") Long propertyId,
                                   @Param("statuses") List<BookingStatus> statuses,
                                   @Param("checkIn") LocalDate checkIn,
                                   @Param("checkOut") LocalDate checkOut);
}
