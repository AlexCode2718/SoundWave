package com.soundwave.backend.service.impl;

import com.soundwave.backend.dto.common.PageResponse;
import com.soundwave.backend.dto.request.ArtistRequest;
import com.soundwave.backend.dto.response.ArtistDetailResponse;
import com.soundwave.backend.dto.response.ArtistResponse;
import com.soundwave.backend.entity.Artist;
import com.soundwave.backend.exception.ConflictException;
import com.soundwave.backend.exception.NotFoundException;
import com.soundwave.backend.mapper.Mappers;
import com.soundwave.backend.repository.AlbumRepository;
import com.soundwave.backend.repository.ArtistRepository;
import com.soundwave.backend.service.ArtistService;
import com.soundwave.backend.service.FileStorageService;
import com.soundwave.backend.util.Pages;
import com.soundwave.backend.util.Sorts;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ArtistServiceImpl implements ArtistService {

    private final ArtistRepository artistRepository;
    private final AlbumRepository albumRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ArtistResponse> list(String search, int page, int size, String sort) {
        var pageable = Pages.of(page, size, Sorts.toSort(sort, "name"));
        return PageResponse.of(artistRepository.search(search, pageable), Mappers::toArtistResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ArtistDetailResponse getById(Long id) {
        Artist artist = artistRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Исполнитель не найден"));
        var albums = albumRepository.findByArtistIdOrderByReleaseDateDesc(id);
        return Mappers.toArtistDetail(artist, albums);
    }

    @Override
    @Transactional
    public ArtistResponse create(ArtistRequest request) {
        if (artistRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("Исполнитель '%s' уже существует".formatted(request.name()));
        }
        Artist artist = new Artist();
        applyRequest(artist, request);
        return Mappers.toArtistResponse(artistRepository.save(artist));
    }

    @Override
    @Transactional
    public ArtistResponse update(Long id, ArtistRequest request) {
        Artist artist = artistRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Исполнитель не найден"));
        if (!artist.getName().equalsIgnoreCase(request.name())
                && artistRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("Исполнитель '%s' уже существует".formatted(request.name()));
        }
        String oldAvatarUrl = artist.getAvatarUrl();
        applyRequest(artist, request);
        Artist saved = artistRepository.save(artist);
        if (oldAvatarUrl != null && !oldAvatarUrl.equals(saved.getAvatarUrl())) {
            fileStorageService.deleteIfUploaded(oldAvatarUrl);
        }
        return Mappers.toArtistResponse(saved);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Artist artist = artistRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Исполнитель не найден"));
        fileStorageService.deleteIfUploaded(artist.getAvatarUrl());
        artistRepository.delete(artist);
    }

    private void applyRequest(Artist artist, ArtistRequest request) {
        artist.setName(request.name());
        artist.setBiography(request.biography());
        artist.setCountry(request.country());
        artist.setAvatarUrl(request.avatarUrl());
    }
}
