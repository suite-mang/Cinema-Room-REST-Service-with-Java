package cinema;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@SpringBootApplication
public class Main {
    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }
}


record Seat(int row, int column, int price){
    Seat(int row, int column){
        this(row, column, row <= 4 ? 10 : 8);
    }
}
record PurchaseRequest(int row, int column) { }
record PurchaseResponse(String token, Seat ticket){}
record ReturnRequest(String token){}
record Stats(int income, int available, int purchased) { }

@JsonPropertyOrder({"rows", "columns", "seats"})
class Cinema{
    private final ArrayList<Seat> seats = new ArrayList<>();
    private final Map<String, Seat> purchased = new HashMap<>();
    private final int totalRows;
    private final int totalCols;

    public Cinema(int totalRows, int totalCols) {
        this.totalRows = totalRows;
        this.totalCols = totalCols;
        for (int r = 1; r <= totalRows; r++) {
            for (int c = 1; c <= totalCols; c++) {
                seats.add(new Seat(r, c));
            }
        }
    }
    public int getRows() { return totalRows; }
    public int getColumns() { return totalCols; }
    public ArrayList<Seat> getSeats() { return seats; }
    // Returns a token for the purchased seat,
    // or null if the seat is already taken.
    public String purchase(int row, int column) {
        boolean removed = seats.removeIf(s -> s.row() == row && s.column() == column);
        if (!removed) {
            return null;
        }
        String token = UUID.randomUUID().toString();
        purchased.put(token, new Seat(row, column));
        return token;
    }

    // Returns the refunded seat, or null if the token is unknown.
    public Seat refund(String token) {
        Seat seat = purchased.remove(token);   // look up AND delete in one step
        if (seat == null) {
            return null;
        }
        seats.add(seat);                        // the seat is available again
        return seat;
    }
    public int income() {
        int total = 0;
        for (Seat s : purchased.values()) {
            total += s.price();
        }
        return total;
    }

    public int availableCount() { return seats.size(); }

    public int purchasedCount() { return purchased.size(); }



}
@RestController // ← tells Spring "this class handles HTTP requests"
class CinemaController{
    private final Cinema cinema = new Cinema(9, 9);

    @GetMapping("/seats") // ← maps GET /seats to this method
    public Cinema getSeats() {
        return cinema;                                  // Spring turns it into JSON
    }

    @PostMapping("/purchase")
    public ResponseEntity<?> purchase(@RequestBody PurchaseRequest req){
        if (req.row() < 1 || req.row() > cinema.getRows()
                || req.column() < 1 || req.column() > cinema.getColumns()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "The number of a row or a column is out of bounds!"));
        }
        String token = cinema.purchase(req.row(), req.column());
        if (token == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "The ticket has been already purchased!"));
        }
        return ResponseEntity.ok(new PurchaseResponse(token, new Seat(req.row(), req.column())));
    }

    @PostMapping("/return")
    public ResponseEntity<?> returnTicket(@RequestBody ReturnRequest req) {
        Seat seat = cinema.refund(req.token());
        if (seat == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Wrong token!"));
        }
        return ResponseEntity.ok(Map.of("ticket", seat));
    }
    @GetMapping("/stats")
    public ResponseEntity<?> stats(@RequestParam(required = false) String password) {
        if (!"super_secret".equals(password)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "The password is wrong!"));
        }
        return ResponseEntity.ok(new Stats(
                cinema.income(),
                cinema.availableCount(),
                cinema.purchasedCount()));
    }

}
