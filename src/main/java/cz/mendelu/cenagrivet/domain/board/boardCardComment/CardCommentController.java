package cz.mendelu.cenagrivet.domain.board.boardCardComment;

import cz.mendelu.cenagrivet.domain.board.boardCard.BoardCardService;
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
@RequestMapping("boardCardComment")
@Validated
public class CardCommentController {
    private final CardCommentService cardCommentService;
    private final BoardCardService boardCardService;

    @Autowired
    public CardCommentController(CardCommentService cardCommentService, BoardCardService boardCardService) {
        this.cardCommentService = cardCommentService;
        this.boardCardService = boardCardService;
    }


    @PostMapping(value = "", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @Valid
    public ObjectResponse<CardCommentResponse> createBoardCardComment(@Valid @RequestBody CardCommentRequest cardCommentRequest) {
        CardComment cardComment = cardCommentRequest.toCardComment(boardCardService);
        CardComment savedCardComment = cardCommentService.saveCardComment(cardComment);
        return ObjectResponse.of(savedCardComment, CardCommentResponse::new);
    }

    @GetMapping(value = "/{cardId}")
    @ResponseStatus(HttpStatus.OK)
    public ArrayResponse<CardCommentResponse> getAllCommentsByCardId(@PathVariable Long cardId) {
        List<CardComment> cardCommentList = cardCommentService.getCardCommentByCardId(cardId);
        return new ArrayResponse<>(
                cardCommentList.stream().map(CardCommentResponse::new).toList(),
                cardCommentList.size()
        );
    }
}
