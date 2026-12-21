package io.github.mosessplitthebits.ge_tracker.price;

import io.github.mosessplitthebits.ge_tracker.flip.Flip;
import io.github.mosessplitthebits.ge_tracker.flip.FlipService;
import io.github.mosessplitthebits.ge_tracker.mover.Mover;
import io.github.mosessplitthebits.ge_tracker.mover.MoverService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class PriceController {

    private final PriceRepository repo;
    private final MoverService moverService;
    private final FlipService flipService;

    public PriceController(PriceRepository repo, MoverService moverService, FlipService flipService) {
        this.repo = repo;
        this.moverService = moverService;
        this.flipService = flipService;
    }

    @GetMapping("/prices/{itemId}/history")
    public List<Price> history(@PathVariable int itemId) {
        return repo.findByItemIdOrderByFetchedAtAsc(itemId);
    }


    @GetMapping("/flips")
    public List<Flip> flips(@RequestParam(defaultValue = "roi") String sort) {
        if("profit".equals(sort)){
            return flipService.topByProfit();
        }
        return flipService.topFlips();
    }

    @GetMapping("/movers")
    public List<Mover> movers() {
        return moverService.topMovers();
    }


}
