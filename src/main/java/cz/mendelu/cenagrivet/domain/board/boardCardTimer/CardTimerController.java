package cz.mendelu.cenagrivet.domain.board.boardCardTimer;

import cz.mendelu.cenagrivet.domain.board.boardCard.BoardCardService;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimer;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimerGroupedByUsername;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.requests.CardTimerRequest;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.responses.CardTimerGroupByUsernameResponse;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.responses.CardTimerResponse;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("boardCardTimer")
@Validated
public class CardTimerController {
    private final CardTimerService cardTimerService;
    private final BoardCardService boardCardService;

    @Autowired
    public CardTimerController(CardTimerService cardTimerService, BoardCardService boardCardService) {
        this.cardTimerService = cardTimerService;
        this.boardCardService = boardCardService;
    }

    @PostMapping(value = "", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Valid
    public ObjectResponse<CardTimerResponse> createCardTimer(@RequestBody CardTimerRequest cardTimerRequest) {
        CardTimer cardTimer = cardTimerRequest.toCardTimer(boardCardService);
        cardTimerService.createCardTimer(cardTimer);
        return new ObjectResponse<>(new CardTimerResponse(cardTimer),1);
    }

    @GetMapping(value = "/{cardId}")
    @ResponseStatus(HttpStatus.OK)
    @Valid
    public ArrayResponse<CardTimerResponse> getCardTimers(@PathVariable Long cardId) {
        List<CardTimer> cardTimers = cardTimerService.getAllCardTimers(cardId);
        return ArrayResponse.of(cardTimers, CardTimerResponse::new);
    }

    @GetMapping(value = "/byProject/{projectId}")
    @ResponseStatus(HttpStatus.OK)
    @Valid
    public ArrayResponse<CardTimerGroupByUsernameResponse> getCardTimersInProject(@PathVariable Long projectId, @RequestParam Long startDay) {
        List<CardTimer> cardTimerList = cardTimerService.getCardTimersByProjectIdAndInterval(projectId, startDay);
        List<CardTimerGroupedByUsername> cardTimerGroupByUsernameList = cardTimerService.getGroupedByUsername(cardTimerList);
        return ArrayResponse.of(cardTimerGroupByUsernameList, CardTimerGroupByUsernameResponse::new);
    }

    @DeleteMapping(value = "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCardTimer(@PathVariable Long id) throws NotFoundException {
        cardTimerService.deleteCardTimer(id);
    }

}
