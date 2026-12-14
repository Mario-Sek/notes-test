-- Old notes and older app versions can keep writing without a category.
ALTER TABLE notes ADD COLUMN category varchar(255);
