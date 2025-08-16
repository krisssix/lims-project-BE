package cz.mendelu.cenagrivet.domain.board.boardCard;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCardPreview;
import cz.mendelu.cenagrivet.domain.board.boardCard.requests.CardOrderRequest;
import cz.mendelu.cenagrivet.domain.board.boardCard.requests.CardsOrderRequest;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.CardTimerService;
import cz.mendelu.cenagrivet.domain.board.boardList.BoardList;
import cz.mendelu.cenagrivet.domain.board.boardList.BoardListService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class BoardCardService {
    private final BoardCardRepository boardCardRepository;
    public BoardCardService(BoardCardRepository boardCardRepository) {
        this.boardCardRepository = boardCardRepository;
    }

    public Optional<BoardCard> createBoardCard(BoardCard boardCard) {
        return Optional.of(boardCardRepository.save(boardCard));
    }

    public BoardCard getBoardCard(Long id) {
        return boardCardRepository.findById(id).orElseThrow(() -> new NotFoundException("Board card not found"));
    }

    public List<BoardCardPreview> changeCardsOrder(CardsOrderRequest cardsOrderRequest, BoardListService boardListService, CardTimerService cardTimerService) {
        List<BoardCardPreview> boardCardPreviews = new ArrayList<>();
        for (CardOrderRequest cardOrderRequest : cardsOrderRequest.getCardOrderRequests()) {
            BoardCard boardCard = getBoardCard(cardOrderRequest.getCardId());
            boardCard.setCardOrder(cardOrderRequest.getNewOrder());
            if (!Objects.equals(boardCard.getBoardList().getId(), cardOrderRequest.getBoardListId())) {
                BoardList newBoardList = boardListService.getBoardListById(cardOrderRequest.getBoardListId()).orElseThrow(() -> new NotFoundException("Boardlist card not found"));
                boardCard.setBoardList(newBoardList);
            }
            boardCard = boardCardRepository.save(boardCard);
            boardCardPreviews.add(new BoardCardPreview(boardCard, cardTimerService));
        }
        return boardCardPreviews;
    }

    public BoardCard changeCardName(String newName, Long id){
        BoardCard boardCard = getBoardCard(id);
        boardCard.setName(newName);
        boardCardRepository.save(boardCard);
        return boardCard;
    }

    public BoardCard changeCardDescription(String newDescription, Long id){
        BoardCard boardCard = getBoardCard(id);
        boardCard.setDescription(newDescription);
        boardCardRepository.save(boardCard);
        return boardCard;
    }

    public BoardCard changeCardMemberUsername(String newUsername, Long id){
        BoardCard boardCard = getBoardCard(id);
        boardCard.setMemberUsername(newUsername);
        boardCardRepository.save(boardCard);
        return boardCard;
    }
}
