package fit.iuh.smartphone.config.hethong;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.convert.DefaultMongoTypeMapper;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;

/** Không ghi trường "_class" vào document (giữ đúng định dạng dữ liệu seed MongoDB). */
@Configuration
public class MongoConfig implements InitializingBean {

    private final MappingMongoConverter converter;

    public MongoConfig(MappingMongoConverter converter) {
        this.converter = converter;
    }

    @Override
    public void afterPropertiesSet() {
        converter.setTypeMapper(new DefaultMongoTypeMapper(null));
    }
}
