CREATE TABLE question (
  id BIGINT PRIMARY KEY,
  text_kr TEXT NOT NULL,
  text_en TEXT NOT NULL
) ENGINE=InnoDB;

CREATE TABLE choice (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  question_id BIGINT NOT NULL,
  text_kr TEXT NOT NULL,
  text_en TEXT NOT NULL,
  CONSTRAINT fk_choice_question FOREIGN KEY (question_id) REFERENCES question(id)
) ENGINE=InnoDB;

CREATE TABLE description (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  question_id BIGINT NOT NULL,
  text TEXT NOT NULL,
  CONSTRAINT fk_description_question FOREIGN KEY (question_id) REFERENCES question(id)
) ENGINE=InnoDB;

CREATE TABLE answer (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  question_id BIGINT NOT NULL,
  choice_id BIGINT NOT NULL,
  CONSTRAINT fk_answer_question FOREIGN KEY (question_id) REFERENCES question(id),
  CONSTRAINT fk_answer_choice FOREIGN KEY (choice_id) REFERENCES choice(id)
) ENGINE=InnoDB;

CREATE TABLE quiz_user (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(320) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_quiz_user_email UNIQUE (email)
) ENGINE=InnoDB;

CREATE TABLE bookmark (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  question_id BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_bookmark_user FOREIGN KEY (user_id) REFERENCES quiz_user(id),
  CONSTRAINT fk_bookmark_question FOREIGN KEY (question_id) REFERENCES question(id),
  CONSTRAINT uq_bookmark_user_question UNIQUE (user_id, question_id)
) ENGINE=InnoDB;
