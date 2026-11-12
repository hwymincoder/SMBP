package com.hwymin.post.api.controller;

import com.hwymin.post.api.dto.MediaResponse;
import com.hwymin.post.application.exception.ServiceException;
import com.hwymin.post.application.usecase.UploadMediaUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/media")
class MediaController {

		private final UploadMediaUseCase upload;

		MediaController(UploadMediaUseCase upload) {
			this.upload = upload;
		}

		@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
		@ResponseStatus(HttpStatus.CREATED)
		MediaResponse upload(@AuthenticationPrincipal Jwt jwt, @RequestParam("file") MultipartFile file) {
			try {
				return MediaResponse.of(upload.upload(CurrentUser.of(jwt), file.getBytes()));
			}
			catch (IOException ex) {
				throw ServiceException.badRequest("file could not be read");
			}
		}
}
