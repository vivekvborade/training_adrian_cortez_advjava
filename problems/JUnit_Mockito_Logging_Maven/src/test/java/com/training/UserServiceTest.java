package com.training;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// 21.4
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository repository;                   // a fake, made by Mockito

    @InjectMocks
    private UserService service;                         // a real one, given the fake repository

    @Test
    void returnsTheUsersName() {
        when(repository.findById(1)).thenReturn(Optional.of(new User(1, "Adrian")));

        assertEquals("Adrian", service.getUserName(1));
        verify(repository).findById(1);                  // checks the service really asked for it
    }

    @Test
    void returnsUnknownWhenThereIsNoUser() {
        when(repository.findById(99)).thenReturn(Optional.empty());

        assertEquals("Unknown", service.getUserName(99));
    }
}
