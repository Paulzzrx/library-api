-- Sample data loaded on startup (H2 only).
INSERT INTO books (title, author, isbn, publication_year, total_copies, available_copies) VALUES
  ('Clean Code', 'Robert C. Martin', '9780132350884', 2008, 3, 2),
  ('The Pragmatic Programmer', 'Andrew Hunt and David Thomas', '9780135957059', 2019, 2, 1),
  ('Effective Java', 'Joshua Bloch', '9780134685991', 2018, 2, 2),
  ('Dom Casmurro', 'Machado de Assis', '9788535910681', 1899, 1, 1);

INSERT INTO members (name, email) VALUES
  ('Ana Souza', 'ana.souza@example.com'),
  ('Bruno Lima', 'bruno.lima@example.com'),
  ('Carla Mendes', 'carla.mendes@example.com');

-- One loan on time and one overdue loan (borrowed 20 days ago, due 6 days ago)
INSERT INTO loans (book_id, member_id, loan_date, due_date, return_date, late_fee) VALUES
  (1, 1, DATEADD('DAY', -3, CURRENT_DATE), DATEADD('DAY', 11, CURRENT_DATE), NULL, NULL),
  (2, 2, DATEADD('DAY', -20, CURRENT_DATE), DATEADD('DAY', -6, CURRENT_DATE), NULL, NULL);
