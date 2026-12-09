tarefa 4 - GERENCIAMENTO DE RESERVAS DE REAGENTES

Implemente o mecanismo de reserva de reagentes necessários às corridas de sequenciamento. A solução deverá considerar a disponibilidade, a validade e a compatibilidade dos lotes, realizando uma distribuição que atenda integralmente à demanda e priorize o aproveitamento dos reagentes com vencimento mais próximo.

REQUISITOS FUNCIONAIS

1. As reservas deverão utilizar exclusivamente lotes compatíveis com as famílias de reagentes solicitadas.
2. Um lote poderá atender diferentes famílias, desde que a quantidade total reservada não ultrapasse seu estoque disponível.
3. Somente lotes dentro da validade poderão ser utilizados, incluindo aqueles cujo vencimento corresponda à data atual.
4. A data de referência deverá ser obtida do relógio da aplicação, considerando o fuso horário America/Bahia.
5. A demanda de cada família de reagentes deverá ser atendida integralmente. Reservas parciais não serão consideradas válidas.
6. Entre as distribuições viáveis, deverá ser selecionada uma que minimize o custo total da reserva, definido pela soma das unidades reservadas multiplicadas pela quantidade de dias restantes até o vencimento dos respectivos lotes.
7. Cada combinação de família e lote utilizada deverá possuir um único registro de reserva, contendo uma quantidade positiva de unidades.
8. As linhas de reserva deverão ser apresentadas em ordem crescente de código da família e, posteriormente, de código do lote.
9. Requisições com o mesmo identificador e conteúdo equivalente deverão produzir um único efeito, independentemente da ordem dos itens apresentados.
10. A repetição de uma reserva anteriormente concluída, com o mesmo identificador, tipo de operação e conteúdo equivalente, deverá retornar o resultado originalmente registrado, com replayed = true, sem produzir novos efeitos, independentemente das condições atuais do estoque e da validade dos lotes.
11. Reservas concluídas pela primeira vez deverão retornar replayed = false.
12. Operações malsucedidas não deverão produzir efeitos persistentes nem consumir definitivamente seus identificadores.

As validações deverão respeitar a seguinte ordem de precedência:

SITUAÇÃO - RESULTADO ESPERADO

1. Identificador da requisição ausente ou em branco - REQUEST_ID_REQUIRED
2. Código da corrida ausente ou em branco - RUN_CODE_REQUIRED
3. Ausência de itens na requisição - EMPTY_REQUEST
4. Item inválido, código ausente ou quantidade não positiva - INVALID_UNITS
5. Famílias repetidas na requisição - DUPLICATE_ITEM
6. Família de reagente inexistente - REAGENT_NOT_FOUND
7. Operação anteriormente registrada - Aplicação das regras de idempotência
8. Impossibilidade de atendimento integral - INSUFFICIENT_STOCK

A reutilização de um identificador de operação com conteúdo ou finalidade diferente deverá retornar OPERATION_ID_CONFLICT. 
Qualquer distribuição viável que alcance o menor custo total será considerada válida. Os débitos de estoque, os registros das reservas e o registro da operação deverão constituir uma única operação atômica. O estoque final de cada lote não poderá ser negativo e deverá corresponder ao estoque inicial descontado das reservas efetivamente confirmadas, inclusive diante de operações concorrentes. 
Chamadas simultâneas com o mesmo identificador de requisição não poderão produzir débitos ou registros de reserva duplicados. 
Quando não for possível atender integralmente à demanda ou ocorrer uma falha durante a execução, nenhuma alteração parcial poderá permanecer registrada. 
O tratamento de conflitos de infraestrutura relacionados à concorrência e de falhas simuladas deverá seguir os mesmos requisitos estabelecidos na Tarefa 3, respeitando o limite total de tentativas configurado especificamente para esta funcionalidade[cite: 1, 2].