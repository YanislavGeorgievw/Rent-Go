package bg.rentgo.rentals;

/** Събитие след връщане. Така модулът не зависи от известията и от AI. */
public record RentalReturned(Long rentalId, Long clientId) {
}
