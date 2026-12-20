package com.seoulgyeol.service;

import com.seoulgyeol.dao.EventDao;
import com.seoulgyeol.dao.FavoriteDao;
import com.seoulgyeol.model.Favorite;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** 찜 비즈니스 로직: 존재하는 행사만 찜할 수 있고, 항상 본인 찜만 다룬다. */
public class FavoriteService {
    private final FavoriteDao favoriteDao;
    private final EventDao eventDao;

    public FavoriteService() {
        this(new FavoriteDao(), new EventDao());
    }

    public FavoriteService(FavoriteDao favoriteDao, EventDao eventDao) {
        this.favoriteDao = favoriteDao;
        this.eventDao = eventDao;
    }

    public List<Favorite> list(long userId) throws SQLException {
        return favoriteDao.findByUser(userId);
    }

    public Optional<Favorite> findForEvent(long userId, long eventId) throws SQLException {
        return favoriteDao.findByUserAndEvent(userId, eventId);
    }

    public Favorite add(long userId, long eventId) throws ValidationException, ResourceNotFoundException, SQLException {
        eventDao.findById(eventId).orElseThrow(() -> new ResourceNotFoundException("행사를 찾을 수 없습니다."));
        try {
            long id = favoriteDao.insert(userId, eventId);
            return favoriteDao.findByIdAndUser(id, userId).orElseThrow(() -> new SQLException("저장한 찜을 다시 읽지 못했습니다."));
        } catch (FavoriteDao.DuplicateFavoriteException e) {
            throw new ValidationException("form", e.getMessage());
        }
    }

    public void remove(long userId, long favoriteId) throws ResourceNotFoundException, SQLException {
        if (!favoriteDao.delete(favoriteId, userId)) {
            throw new ResourceNotFoundException("찜을 찾을 수 없습니다.");
        }
    }
}
