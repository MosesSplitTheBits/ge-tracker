package io.github.mosessplitthebits.ge_tracker;

import org.springframework.data.domain.Limit;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class PriceController {

    private final PriceRepository repo;
    private final MoverService moverService;

    public PriceController(PriceRepository repo, MoverService moverService) {
        this.repo = repo;
        this.moverService = moverService;
    }

    @GetMapping("/prices/{itemId}/history")
    public List<Price> history(@PathVariable int itemId) {
        return repo.findByItemIdOrderByFetchedAtAsc(itemId);
    }

    @GetMapping("/flips")
    public List<Price> flips() {
        return repo.findTopMargins(Limit.of(20));
    }

    @GetMapping("/movers")
    public List<Mover> movers() {
        return moverService.topMovers();
    }


}
