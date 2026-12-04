package school.sptech.cursos.config;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.amqp.autoconfigure.RabbitListenerRetrySettingsCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}")
    private String exchangeName;

    @Value("${app.rabbitmq.queue.pagamento-aprovado}")
    private String filaPagamentoAprovado;

    @Value("${app.rabbitmq.routingkey.pagamento-aprovado}")
    private String routingKeyPagamentoAprovado;

    @Value("${app.rabbitmq.dlx}")
    private String deadLetterExchangeName;

    @Value("${app.rabbitmq.queue.pagamento-aprovado-dlq}")
    private String filaPagamentoAprovadoDlq;

    @Value("${app.rabbitmq.routingkey.pagamento-aprovado-dlq}")
    private String routingKeyPagamentoAprovadoDlq;

    @Bean
    public TopicExchange pagamentosExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue pagamentoAprovadoQueue() {
        return QueueBuilder.durable(filaPagamentoAprovado)
                .withArgument("x-dead-letter-exchange", deadLetterExchangeName)
                .withArgument("x-dead-letter-routing-key", routingKeyPagamentoAprovadoDlq)
                .build();
    }

    @Bean
    public Binding pagamentoAprovadoBinding(Queue pagamentoAprovadoQueue, TopicExchange pagamentosExchange) {
        return BindingBuilder
                .bind(pagamentoAprovadoQueue)
                .to(pagamentosExchange)
                .with(routingKeyPagamentoAprovado);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(deadLetterExchangeName);
    }

    @Bean
    public Queue pagamentoAprovadoDlq() {
        return QueueBuilder.durable(filaPagamentoAprovadoDlq).build();
    }

    @Bean
    public Binding pagamentoAprovadoDlqBinding(Queue pagamentoAprovadoDlq, DirectExchange deadLetterExchange) {
        return BindingBuilder
                .bind(pagamentoAprovadoDlq)
                .to(deadLetterExchange)
                .with(routingKeyPagamentoAprovadoDlq);
    }

    @Bean
    public RabbitListenerRetrySettingsCustomizer naoRepetirFalhasDefinitivas() {
        return settings -> settings.setExceptionPredicate(RabbitMQConfig::deveTentarDeNovo);
    }

    static boolean deveTentarDeNovo(Throwable erro) {
        for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
            if (causa instanceof AmqpRejectAndDontRequeueException || causa instanceof MessageConversionException) {
                return false;
            }
        }
        return true;
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter);
        return rabbitTemplate;
    }
}
