package com.dorm.modules.app.service.assistant;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.dorm.business.error.*;
import com.dorm.modules.app.client.assistant.AppAssistantClient;
import com.dorm.modules.app.dto.assistant.AppAssistantDtos;
import org.junit.jupiter.api.Test;

class AppAssistantServiceTest {
    @Test void rejectsInvalidPaginationBeforeCallingPython() {
        var client=mock(AppAssistantClient.class);var service=new AppAssistantService(client,true);
        for(int[] page:new int[][]{{0,20},{1,0},{1,51},{-1,20}}) {
            assertThatThrownBy(()->service.conversations(7,"h5","trace",page[0],page[1]))
                    .isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.reason()).isEqualTo(BusinessFailure.INVALID_INPUT));
            assertThatThrownBy(()->service.messages(7,"h5","trace","10d9161e-b674-46aa-ac1b-c1c1f9618715",page[0],page[1]))
                    .isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.reason()).isEqualTo(BusinessFailure.INVALID_INPUT));
        }
        verifyNoInteractions(client);
    }
    @Test void appliesFeatureClientAndTextValidationToStream() {
        var client=mock(AppAssistantClient.class);var service=new AppAssistantService(client,true);
        assertThatThrownBy(()->new AppAssistantService(client,false).stream(7,"h5","trace",new AppAssistantDtos.MessageInput(null,"你好")))
                .isInstanceOfSatisfying(BusinessException.class,e->assertThat(e.reason()).isEqualTo(BusinessFailure.FEATURE_UNAVAILABLE));
        assertThatThrownBy(()->service.stream(7,"h5","trace",new AppAssistantDtos.MessageInput(null," "))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(()->service.stream(7,"unknown","trace",new AppAssistantDtos.MessageInput(null,"你好"))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(()->service.stream(7,"h5","trace",new AppAssistantDtos.MessageInput("bad-uuid","你好"))).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(client);
    }
}
