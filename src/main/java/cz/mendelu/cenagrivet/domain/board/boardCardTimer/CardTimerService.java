package cz.mendelu.cenagrivet.domain.board.boardCardTimer;

import cz.mendelu.cenagrivet.domain.board.boardCard.models.BoardCard;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimer;
import cz.mendelu.cenagrivet.domain.board.boardCardTimer.models.CardTimerGroupedByUsername;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CardTimerService {
    private final CardTimerRepository cardTimerRepository;

    public CardTimerService(CardTimerRepository cardTimerRepository) {
        this.cardTimerRepository = cardTimerRepository;
    }

    public CardTimer createCardTimer(CardTimer cardTimer) {
        return cardTimerRepository.save(cardTimer);
    }

    public List<CardTimer> getAllCardTimers(Long cardId) {
        return cardTimerRepository.getAllByCard_Id(cardId);
    }

    public List<CardTimerGroupedByUsername> getGroupedByUsername(BoardCard boardCard){
        List<CardTimerGroupedByUsername> cardTimerGroupedByUsernameList = new ArrayList<>();
        if(boardCard.getCardTimers() != null){
            Set<String> nameSet = boardCard.getCardTimers()
                    .stream()
                    .map(CardTimer::getUsername)
                    .collect(Collectors.toSet());
            nameSet.forEach(name -> {
                Long sum = boardCard.getCardTimers()
                        .stream().filter(t -> t.getUsername().equals(name))
                        .map(cardTimer -> cardTimer.getEndTime() - cardTimer.getStartTime())
                        .reduce(0L, Long::sum);
                cardTimerGroupedByUsernameList.add(new CardTimerGroupedByUsername(name, sum));
            });
        }
        return cardTimerGroupedByUsernameList;
    }

    public List<CardTimerGroupedByUsername> getGroupedByUsername(List<CardTimer> cardTimers) {
        List<CardTimerGroupedByUsername> list = new ArrayList<>();
        Set<String> nameSet = cardTimers
                .stream()
                .map(CardTimer::getUsername)
                .collect(Collectors.toSet());
        nameSet.forEach(name -> {
            Long sum = cardTimers.stream().filter(c -> c.getUsername().equals(name))
                    .map(c -> c.getEndTime() - c.getStartTime())
                    .reduce(0L, Long::sum);
            list.add(new CardTimerGroupedByUsername(name, sum));
        });
        return list;
    }

    public List<CardTimer> getCardTimersByProjectIdAndInterval(Long projectId, Long from) {
        return cardTimerRepository.getCardTimerByCard_Project_IdAndEndTimeGreaterThan(projectId, from);
    }

    public void deleteCardTimer(Long id) {
        cardTimerRepository.deleteById(id);
    }

}
