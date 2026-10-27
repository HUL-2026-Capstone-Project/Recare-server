package com.recare.hospital

import com.recare.hospital.dto.HospitalResponse
import com.recare.hospital.service.HospitalService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doReturn
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageImpl
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext

@SpringBootTest
@ActiveProfiles("test")
class HospitalResponseContractTest {
    @Autowired
    private lateinit var context: WebApplicationContext

    @MockitoBean
    private lateinit var service: HospitalService

    private lateinit var mvc: MockMvc

    @BeforeEach
    fun setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build()
    }

    @Test
    fun `list and detail responses retain isDesignated for both boolean values`() {
        for (designated in listOf(true, false)) {
            val hospital = HospitalResponse(
                id = 1L,
                institutionCode = "TEST001",
                name = "테스트 병원",
                postalCode = null,
                address = "테스트 주소",
                phone = null,
                isDesignated = designated,
                specialty = null,
                supportsCompensation = true,
                latitude = null,
                longitude = null
            )
            doReturn(PageImpl(listOf(hospital))).`when`(service)
                .search(null, null, null, null, null, null, 5.0, 0, 20)
            doReturn(hospital).`when`(service).getById(1L)

            mvc.perform(get("/api/v1/hospitals"))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.content[0].isDesignated").value(designated))
                .andExpect(jsonPath("$.content[0].designated").doesNotExist())

            mvc.perform(get("/api/v1/hospitals/1"))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.isDesignated").value(designated))
                .andExpect(jsonPath("$.designated").doesNotExist())
        }
    }

    @Test
    fun `OpenAPI documents the same isDesignated property as hospital responses`() {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.components.schemas.HospitalResponse.properties.isDesignated.type").value("boolean"))
            .andExpect(jsonPath("$.components.schemas.HospitalResponse.properties.designated").doesNotExist())
    }
}
