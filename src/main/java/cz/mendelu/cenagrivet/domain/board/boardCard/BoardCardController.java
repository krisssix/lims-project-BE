package cz.mendelu.cenagrivet.domain.board.boardCard;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCardPreview;
import cz.mendelu.cenagrivet.domain.board.boardCard.requests.*;
import cz.mendelu.cenagrivet.domain.board.boardCard.responses.BoardCardResponse;
import cz.mendelu.cenagrivet.domain.board.boardCard.responses.CardDescriptionResponse;
import cz.mendelu.cenagrivet.domain.board.boardCard.responses.CardMemberUsernameResponse;
import cz.mendelu.cenagrivet.domain.board.boardCard.responses.CardNameResponse;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.CardTimerService;
import cz.mendelu.cenagrivet.domain.board.boardList.BoardListService;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import cz.mendelu.cenagrivet.utils.response.ArrayResponse;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import jakarta.validation.Valid;
import jakarta.validation.ValidationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:3000")
@RestController
@RequestMapping("boardCard")
@Validated
public class BoardCardController {
    private final BoardCardService boardCardService;
    private final BoardListService boardListService;
    private final ProjectService projectService;
    private final CardTimerService cardTimerService;

    @Autowired
    public BoardCardController(BoardCardService boardCardService, BoardListService boardListService, ProjectService projectService, CardTimerService cardTimerService) {
        this.boardCardService = boardCardService;
        this.boardListService = boardListService;
        this.projectService = projectService;
        this.cardTimerService = cardTimerService;
    }

    @PostMapping(value = "/", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Valid
    public ObjectResponse<BoardCardResponse> createBoardCard(@Valid @RequestBody BoardCardRequest boardCardRequest) {
        BoardCard boardCard = new BoardCard();
        boardCardRequest.toBoardCard(boardCard, boardListService, projectService);
        BoardCard response = boardCardService.createBoardCard(boardCard).orElseThrow(ValidationException::new);
        return ObjectResponse.of(response, BoardCardResponse::new);
    }

    @GetMapping(value = "/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<BoardCardResponse> getCardById(@PathVariable Long id) throws NotFoundException {
        BoardCard findedBoardCard = boardCardService.getBoardCard(id);

        return ObjectResponse.of(findedBoardCard, BoardCardResponse::new);
    }

    @PatchMapping(value = "/cardsOrder/", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<BoardCardPreview> cardsOrderChanged(@RequestBody CardsOrderRequest cardsOrderRequest) {
        List<BoardCardPreview> boardCardPreviews = boardCardService.changeCardsOrder(cardsOrderRequest, boardListService, cardTimerService);
        return new ArrayResponse<>(boardCardPreviews, boardCardPreviews.size());
    }

    @PatchMapping(value = "/name/{id}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<CardNameResponse> cardNameChanged(@PathVariable Long id, @RequestBody CardNameRequest cardNameRequest) {
        BoardCard boardCard = boardCardService.changeCardName(cardNameRequest.getName(), id);
        return ObjectResponse.of(boardCard, CardNameResponse::new);
    }

    @PatchMapping(value = "/description/{id}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<CardDescriptionResponse> cardDescriptionChanged(@PathVariable Long id, @RequestBody CardDescriptionRequest cardDescriptionRequest) {
        BoardCard boardCard = boardCardService.changeCardDescription(cardDescriptionRequest.getDescription(), id);
        return ObjectResponse.of(boardCard, CardDescriptionResponse::new);
    }

    @PatchMapping(value = "/memberUsername/{id}", produces = "application/json")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<CardMemberUsernameResponse> cardMemberUsernameChanged(@PathVariable Long id, @RequestBody CardMemberUsernameRequest cardMemberUsernameRequest) {
        BoardCard boardCard = boardCardService.changeCardMemberUsername(cardMemberUsernameRequest.getMemberUsername(), id);
        return ObjectResponse.of(boardCard, CardMemberUsernameResponse::new);
    }

}
