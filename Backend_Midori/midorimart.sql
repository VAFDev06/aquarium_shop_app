-- MySQL dump 10.13  Distrib 8.0.41, for Win64 (x86_64)
--
-- Host: localhost    Database: midorimart
-- ------------------------------------------------------
-- Server version	8.0.41

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `address`
--

DROP TABLE IF EXISTS `address`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `address` (
  `id` int NOT NULL AUTO_INCREMENT,
  `userId` int NOT NULL,
  `create_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `hotel_id` int NOT NULL,
  `room_number` varchar(20) COLLATE utf8mb3_unicode_ci NOT NULL,
  `guest_name` varchar(50) COLLATE utf8mb3_unicode_ci NOT NULL,
  `guest_phone` varchar(10) COLLATE utf8mb3_unicode_ci NOT NULL DEFAULT '',
  `note` varchar(255) COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `userId` (`userId`),
  KEY `fk_address_hotel` (`hotel_id`),
  CONSTRAINT `address_ibfk_2` FOREIGN KEY (`userId`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_address_hotel` FOREIGN KEY (`hotel_id`) REFERENCES `hotels` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=24 DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `address`
--

LOCK TABLES `address` WRITE;
/*!40000 ALTER TABLE `address` DISABLE KEYS */;
INSERT INTO `address` VALUES (14,1,'2025-12-18 17:00:00',NULL,1,'','','',NULL),(15,42,'2026-05-08 16:32:46',NULL,1,'','','',NULL),(16,43,'2026-05-20 06:47:08',NULL,1,'','','',NULL),(17,45,'2026-05-24 01:42:45','2026-05-24 01:48:45',1,'','','',NULL),(18,45,'2026-05-24 01:47:52','2026-05-24 01:50:46',1,'','','',NULL),(19,45,'2026-05-24 01:50:18',NULL,1,'','','',NULL),(20,44,'2026-05-28 08:22:58',NULL,1,'','','',NULL),(21,46,'2026-06-21 13:07:21',NULL,1,'','','',NULL),(22,47,'2026-06-21 13:20:21',NULL,1,'','','',NULL),(23,48,'2026-08-15 08:42:02',NULL,1,'KA206','Nguyễn Văn Phúc','0325863502',NULL);
/*!40000 ALTER TABLE `address` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `blogs`
--

DROP TABLE IF EXISTS `blogs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `blogs` (
  `id` int NOT NULL AUTO_INCREMENT,
  `title` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `description` text CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci,
  `content` longtext CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci,
  `image` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  `category_id` int DEFAULT NULL,
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `fk_blogs_categories` (`category_id`),
  CONSTRAINT `fk_blogs_categories` FOREIGN KEY (`category_id`) REFERENCES `categories_blog` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `blogs`
--

LOCK TABLES `blogs` WRITE;
/*!40000 ALTER TABLE `blogs` DISABLE KEYS */;
INSERT INTO `blogs` VALUES (1,'Welcome to our 24/7 In-Room Mart','Discover the ultimate convenience of our in-room delivery service, available 24/7 for all our guests.','Experience Luxury at Your Fingertips\n\nForget about stepping out late at night to grab a quick snack or a forgotten toothbrush. Our new Hotel Mart application allows you to browse and order from a wide selection of premium products directly from your smartphone.\n\nFrom ice-cold beverages and local Da Nang delicacies to essential personal care items, everything is just a tap away. Our dedicated staff guarantees delivery to your room within 5 to 10 minutes. Enjoy your stay without any interruptions!','blog1.jpg',3,'2026-08-16 00:49:07'),(2,'Top 5 Midnight Snacks for Your Movie Marathon','Planning a late-night movie in your room? Here are the best snacks you can order right now.','Cravings Satisfied Instantly\n\nThere is nothing better than winding down after a long day of exploring the city with a good movie and great snacks. Here are our top recommendations available on the Mart:\n\n- Lay\'s Classic Potato Chips: Crispy, salty, and universally loved.\n- Spicy Beef Jerky: A local favorite that pairs perfectly with cold beer.\n- Cup Noodles: For when you need something warm and comforting.\n- Heineken Beer: Served ice-cold for maximum refreshment.\n- Mixed Nuts: A healthy yet satisfying crunch.\n\nOpen the Food & Drinks section to order these combos now!','blog2.jpg',1,'2026-08-16 00:49:07');
/*!40000 ALTER TABLE `blogs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `cart`
--

DROP TABLE IF EXISTS `cart`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `cart` (
  `id` int NOT NULL AUTO_INCREMENT,
  `userId` int NOT NULL,
  `productId` int NOT NULL,
  `quantity` int NOT NULL DEFAULT '1',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `unique_user_product` (`userId`,`productId`),
  KEY `fk_cart_product` (`productId`),
  CONSTRAINT `fk_cart_product` FOREIGN KEY (`productId`) REFERENCES `products` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_cart_user` FOREIGN KEY (`userId`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `cart`
--

LOCK TABLES `cart` WRITE;
/*!40000 ALTER TABLE `cart` DISABLE KEYS */;
/*!40000 ALTER TABLE `cart` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categories`
--

DROP TABLE IF EXISTS `categories`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categories` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `description` longtext CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categories`
--

LOCK TABLES `categories` WRITE;
/*!40000 ALTER TABLE `categories` DISABLE KEYS */;
INSERT INTO `categories` VALUES (1,'Food & Drinks','Snacks, beverages, instant meals, and local delicacies.','2026-08-15 17:49:07',NULL),(2,'Personal Care','Toiletries, skincare, dental care, and hygiene products.','2026-08-15 17:49:07',NULL),(3,'Household','Daily essentials, cleaning supplies, and room utilities.','2026-08-15 17:49:07',NULL),(4,'Stationery','Pens, notebooks, office supplies for business travelers.','2026-08-15 17:49:07',NULL),(5,'Others','Electronics, souvenirs, and miscellaneous travel gear.','2026-08-15 17:49:07',NULL);
/*!40000 ALTER TABLE `categories` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `categories_blog`
--

DROP TABLE IF EXISTS `categories_blog`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `categories_blog` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `categories_blog`
--

LOCK TABLES `categories_blog` WRITE;
/*!40000 ALTER TABLE `categories_blog` DISABLE KEYS */;
INSERT INTO `categories_blog` VALUES (1,'Promotions & Offers'),(2,'Local Travel Guides'),(3,'Hotel Amenities & Tips');
/*!40000 ALTER TABLE `categories_blog` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `conversations`
--

DROP TABLE IF EXISTS `conversations`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `conversations` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `admin_id` int NOT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `user_id` (`user_id`,`admin_id`),
  KEY `admin_id` (`admin_id`),
  CONSTRAINT `conversations_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `conversations_ibfk_2` FOREIGN KEY (`admin_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `conversations`
--

LOCK TABLES `conversations` WRITE;
/*!40000 ALTER TABLE `conversations` DISABLE KEYS */;
INSERT INTO `conversations` VALUES (1,1,41,'2026-05-09 03:55:16','2026-05-09 03:55:16'),(6,42,1,'2026-05-09 10:21:40','2026-05-13 07:50:06'),(7,43,1,'2026-05-09 12:41:28','2026-05-13 08:40:23'),(8,43,42,'2026-05-13 08:46:04','2026-05-27 01:29:51'),(9,44,42,'2026-05-13 14:22:44','2026-05-28 08:25:39'),(10,45,42,'2026-05-24 01:46:15','2026-05-24 01:46:15'),(11,48,42,'2026-08-16 16:23:28','2026-08-16 16:30:20');
/*!40000 ALTER TABLE `conversations` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `hotels`
--

DROP TABLE IF EXISTS `hotels`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `hotels` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(100) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `status` tinyint(1) DEFAULT '1',
  `address` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  `phone` varchar(15) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  `image_url` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  `description` text CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `hotels`
--

LOCK TABLES `hotels` WRITE;
/*!40000 ALTER TABLE `hotels` DISABLE KEYS */;
INSERT INTO `hotels` VALUES (1,'InterContinental Resort',1,'39 Võ Nguyên Giáp, Ngũ Hành Sơn, Đà Nẵng','02363998888',NULL,NULL,'2026-08-15 17:49:07',NULL),(2,'Hyatt Regency',1,'5 Trường Sa, Hòa Hải, Ngũ Hành Sơn, Đà Nẵng','02363811234',NULL,NULL,'2026-08-15 17:49:07',NULL),(3,'Furama Resort Đà Nẵng',1,'68 Hồ Xuân Hương, Ngũ Hành Sơn, Đà Nẵng','02363847333',NULL,NULL,'2026-08-15 17:49:07',NULL),(4,'Premier Village Đà Nẵng Resort',1,'99 Võ Nguyên Giáp, Ngũ Hành Sơn, Đà Nẵng','02363919999',NULL,NULL,'2026-08-15 17:49:07',NULL),(5,'Naman Retreat',1,'Trường Sa, Hòa Hải, Ngũ Hành Sơn, Đà Nẵng','02363959888',NULL,NULL,'2026-08-15 17:49:07',NULL),(6,'Melia Đà Nẵng',1,'19 Trường Sa, Hòa Hải, Ngũ Hành Sơn, Đà Nẵng','02363979888',NULL,NULL,'2026-08-15 17:49:07',NULL);
/*!40000 ALTER TABLE `hotels` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `messages`
--

DROP TABLE IF EXISTS `messages`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `messages` (
  `id` int NOT NULL AUTO_INCREMENT,
  `conversation_id` int NOT NULL,
  `sender_id` int NOT NULL,
  `message` text,
  `message_type` varchar(20) DEFAULT 'text',
  `is_read` tinyint(1) DEFAULT '0',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `sender_id` (`sender_id`),
  KEY `idx_conversation` (`conversation_id`),
  KEY `idx_created_at` (`created_at`),
  CONSTRAINT `messages_ibfk_1` FOREIGN KEY (`conversation_id`) REFERENCES `conversations` (`id`),
  CONSTRAINT `messages_ibfk_2` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=65 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `messages`
--

LOCK TABLES `messages` WRITE;
/*!40000 ALTER TABLE `messages` DISABLE KEYS */;
INSERT INTO `messages` VALUES (1,1,1,'Shop ơi, bể cá thủy sinh mã SP01 còn hàng không ạ?','text',0,'2026-05-09 03:55:16'),(6,6,42,'q','text',0,'2026-05-09 10:21:40'),(7,6,42,'quy','text',0,'2026-05-09 10:22:21'),(8,6,42,'hh','text',0,'2026-05-09 10:23:34'),(9,6,42,'con b\n\nd','text',0,'2026-05-09 11:29:57'),(10,6,42,'rtrtyttytrtty','text',0,'2026-05-09 11:30:03'),(11,6,1,'Chào bạn! Shop Aquarium xin nghe ạ, mình có thể giúp gì cho bạn?','text',1,'2026-05-09 11:31:00'),(12,6,1,'Dạ mẫu bể cá bạn hỏi hiện tại bên mình vẫn còn hàng nhé.','text',1,'2026-05-09 11:32:00'),(13,6,1,'Bạn cho shop xin địa chỉ cụ thể để shop kiểm tra phí ship nha!','text',1,'2026-05-09 11:33:00'),(14,6,42,'hi','text',0,'2026-05-09 12:38:23'),(15,7,43,'hi','text',0,'2026-05-09 12:41:28'),(16,6,1,'Bạn cho shop xin địa chỉ cụ thể để shop kiểm tra phí ship nha!','text',1,'2026-05-09 12:48:00'),(17,6,1,'Bạn cho shop xin địa chỉ cụ thể để shop kiểm tra phí ship nha!','text',1,'2026-05-09 12:50:00'),(18,6,42,'hi','text',0,'2026-05-09 14:41:39'),(19,6,42,'1778343984618_temp_chat_image.jpg','image',0,'2026-05-09 16:26:24'),(20,6,42,'hi\nd','text',0,'2026-05-09 16:54:58'),(21,6,1,'Bạn cho shop xin địa chỉ cụ thể để shop kiểm tra phí ship nha!','text',1,'2026-05-09 14:57:00'),(22,6,42,'??','text',0,'2026-05-10 01:49:08'),(23,6,42,'t','text',0,'2026-05-13 07:07:10'),(24,6,42,'hi','text',0,'2026-05-13 07:50:06'),(25,7,43,'de','text',0,'2026-05-13 08:40:24'),(26,8,43,'hi','text',1,'2026-05-13 08:46:04'),(27,8,43,'tien','text',1,'2026-05-13 08:46:10'),(28,8,43,'i','text',1,'2026-05-13 09:18:55'),(29,8,43,'hiss','text',1,'2026-05-13 13:30:42'),(30,8,43,'r','text',1,'2026-05-13 13:44:37'),(31,8,43,'phcu','text',1,'2026-05-13 14:05:11'),(32,8,43,'de','text',1,'2026-05-13 14:11:44'),(33,8,42,'hi','text',1,'2026-05-13 14:19:03'),(34,8,42,'chào bạn cần giúp đỡ gì','text',1,'2026-05-13 14:19:30'),(35,8,43,'dell','text',1,'2026-05-13 14:19:35'),(36,8,42,'fg','text',1,'2026-05-13 14:20:35'),(37,8,42,'chat/1778682051_admin_6a0488c3a1e8e.png','image',1,'2026-05-13 14:20:51'),(38,8,43,'1778682076256_temp_chat_image.jpg','image',1,'2026-05-13 14:21:16'),(39,9,44,'hi','text',1,'2026-05-13 14:22:44'),(40,9,42,'sffff','text',1,'2026-05-13 14:23:10'),(41,8,42,'mm','text',1,'2026-05-13 14:23:49'),(42,8,42,'chào bạn','text',1,'2026-05-14 01:48:41'),(43,8,42,'nạp car','text',1,'2026-05-14 01:48:52'),(44,8,42,'hi','text',1,'2026-05-14 01:52:06'),(45,8,43,'1779239377183_temp_chat_image.jpg','image',1,'2026-05-20 01:09:37'),(46,8,43,'1779239377183_temp_chat_image.jpg','image',1,'2026-05-20 01:09:37'),(47,8,42,'1779240918_admin_6a0d0fd6a8b4e.png','image',1,'2026-05-20 01:35:18'),(48,8,42,'1779241245_admin_6a0d111d34ebf.png','image',1,'2026-05-20 01:40:45'),(49,8,42,'1779241535_admin_6a0d123f3eec8.png','image',1,'2026-05-20 01:45:35'),(50,8,42,'1779241699_admin_6a0d12e35bb77.png','image',1,'2026-05-20 01:48:19'),(51,8,43,'1779242733910_temp_chat_image.jpg','image',1,'2026-05-20 02:05:34'),(52,8,43,'hi','text',1,'2026-05-20 03:22:21'),(53,8,43,'1779247492990_temp_chat_image.jpg','image',1,'2026-05-20 03:24:53'),(54,8,43,'hi','text',1,'2026-05-20 07:54:12'),(55,8,43,'hi','text',1,'2026-05-20 08:11:06'),(56,10,45,'hi','text',1,'2026-05-24 01:46:15'),(57,8,43,'Hi','text',1,'2026-05-27 01:29:51'),(58,9,44,'xin co','text',1,'2026-05-28 08:20:18'),(59,9,44,'hu','text',1,'2026-05-28 08:25:06'),(60,9,42,'cái gì','text',1,'2026-05-28 08:25:20'),(61,9,42,'tao muốn hỏi cái này','text',1,'2026-05-28 08:25:39'),(62,11,48,'Excuse me, what time do you close?','text',1,'2026-08-16 16:23:28');
/*!40000 ALTER TABLE `messages` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notifications`
--

DROP TABLE IF EXISTS `notifications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notifications` (
  `id` int NOT NULL AUTO_INCREMENT,
  `userId` int DEFAULT NULL,
  `title` varchar(255) DEFAULT NULL,
  `message` text,
  `is_read` tinyint(1) DEFAULT '0',
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=31 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notifications`
--

LOCK TABLES `notifications` WRITE;
/*!40000 ALTER TABLE `notifications` DISABLE KEYS */;
INSERT INTO `notifications` VALUES (27,48,'Order placed successfully ?️','Your COD order worth 45.000 VND has been received. Our staff will bring it to your room shortly!',0,'2026-08-15 17:15:36'),(28,48,'ZaloPay payment successful ?','Your order worth 45.000 VND has been successfully paid. Our staff will bring it to your room shortly!',0,'2026-08-15 17:18:46'),(29,48,'Order placed successfully ?️','Your COD order worth 85.000 VND has been received. Our staff will bring it to your room shortly!',0,'2026-08-16 16:07:20'),(30,48,'Order placed successfully ?️','Your COD order worth 155.000 VND has been received. Our staff will bring it to your room shortly!',0,'2026-08-16 16:07:42');
/*!40000 ALTER TABLE `notifications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `orderdetails`
--

DROP TABLE IF EXISTS `orderdetails`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orderdetails` (
  `id` int NOT NULL AUTO_INCREMENT,
  `orderId` int NOT NULL,
  `productId` int NOT NULL,
  `productName` varchar(30) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `categoryId` int DEFAULT NULL,
  `price` int NOT NULL,
  `productQuantity` int NOT NULL,
  `status` int DEFAULT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `orderId` (`orderId`),
  KEY `productId` (`productId`),
  CONSTRAINT `orderdetails_ibfk_1` FOREIGN KEY (`orderId`) REFERENCES `orders` (`id`),
  CONSTRAINT `orderdetails_ibfk_2` FOREIGN KEY (`productId`) REFERENCES `products` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `orderdetails`
--

LOCK TABLES `orderdetails` WRITE;
/*!40000 ALTER TABLE `orderdetails` DISABLE KEYS */;
INSERT INTO `orderdetails` VALUES (1,1,1,'Lavie Mineral Water 500ml',NULL,15000,2,NULL,NULL,NULL),(2,1,2,'Coca-Cola Original 320ml',NULL,25000,1,NULL,NULL,NULL),(3,2,2,'Coca-Cola Original 320ml',NULL,25000,5,NULL,NULL,NULL);
/*!40000 ALTER TABLE `orderdetails` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `orders`
--

DROP TABLE IF EXISTS `orders`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `id` int NOT NULL AUTO_INCREMENT,
  `userId` int NOT NULL,
  `addressid` int NOT NULL,
  `total` int NOT NULL,
  `status` varchar(20) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `deliveryStatus` varchar(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'pending',
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `staff_id` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `userId` (`userId`),
  KEY `fk_orders_staff` (`staff_id`),
  KEY `fk_orders_address` (`addressid`),
  CONSTRAINT `fk_orders_staff` FOREIGN KEY (`staff_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_orders_users` FOREIGN KEY (`userId`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_orders_address` FOREIGN KEY (`addressid`) REFERENCES `address` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `orders`
--

LOCK TABLES `orders` WRITE;
/*!40000 ALTER TABLE `orders` DISABLE KEYS */;
INSERT INTO `orders` VALUES (1,48,23,85000,'paid','delivered','2026-08-16 16:07:20',NULL,NULL),(2,48,23,155000,'pending','shipping','2026-08-16 16:07:42',NULL,NULL);
/*!40000 ALTER TABLE `orders` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `product_images`
--

DROP TABLE IF EXISTS `product_images`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `product_images` (
  `id` int NOT NULL AUTO_INCREMENT,
  `image_path` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL,
  `product_id` int NOT NULL,
  PRIMARY KEY (`id`),
  KEY `productId` (`product_id`),
  CONSTRAINT `fk_product_images` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `product_images`
--

LOCK TABLES `product_images` WRITE;
/*!40000 ALTER TABLE `product_images` DISABLE KEYS */;
INSERT INTO `product_images` VALUES (1,'nuoc-khoang-lavie-500ml-500x500.webp',1),(2,'coca.jpg',2),(3,'heniken.jpg',3),(4,'tiger.jpg',4),(5,'Small Office Scissors.jpg',44),(6,'A4 Document Envelopes (3 pcs).jpg',46),(7,'Universal Travel Adapter.jpg',45),(8,'Fast Charging Cable (Type-C).jpg',47),(9,'iPhone Lightning Cable.jpg',48),(10,'Standard Playing Cards.jpg',49),(11,'Da Nang Souvenir Keychain.jpg',50);
/*!40000 ALTER TABLE `product_images` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `products`
--

DROP TABLE IF EXISTS `products`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `products` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(40) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `description` longtext CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `price` int NOT NULL,
  `quantity` int NOT NULL,
  `categoryId` int NOT NULL,
  `created_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `categoryId` (`categoryId`),
  CONSTRAINT `products_ibfk_1` FOREIGN KEY (`categoryId`) REFERENCES `categories` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=51 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `products`
--

LOCK TABLES `products` WRITE;
/*!40000 ALTER TABLE `products` DISABLE KEYS */;
INSERT INTO `products` VALUES (1,'Lavie Mineral Water 500ml','Brand: Nestle. Origin: Vietnam. Ingredients: 100% natural mineral water containing essential minerals like Calcium, Magnesium, and Potassium. A refreshing and essential hydration choice for your daily activities.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',15000,100,1,'2026-08-15 17:49:07',NULL),(2,'Coca-Cola Original 320ml','Brand: Coca-Cola. Origin: USA. Ingredients: Carbonated water, high fructose corn syrup, caramel color, phosphoric acid, natural flavors, caffeine. The classic, ice-cold refreshment to instantly quench your thirst.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',25000,50,1,'2026-08-15 17:49:07',NULL),(3,'Heineken Lager Beer Cans','Brand: Heineken. Origin: Netherlands. Ingredients: Purified water, malted barley, hops, and A-Yeast. Alcohol by volume (ABV): 5.0%. A premium imported lager beer with a crisp and perfectly balanced taste.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',45000,60,1,'2026-08-15 17:49:07',NULL),(4,'Tiger Crystal Beer 330ml','Brand: Tiger. Origin: Singapore. Ingredients: Water, malted barley, hops. ABV: 4.6%. Filtered at sub-zero temperatures for a remarkably smooth, crisp, and refreshing local favorite.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',35000,80,1,'2026-08-15 17:49:07',NULL),(5,'Lipton Iced Tea Peach','Brand: Lipton. Origin: UK. Ingredients: Water, sugar, black tea extract, peach juice concentrate, citric acid. A sweet, revitalizing, and perfectly chilled peach tea for a sunny day.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',20000,40,1,'2026-08-15 17:49:07',NULL),(6,'Red Bull Energy Drink','Brand: Red Bull. Origin: Thailand. Ingredients: Water, sucrose, glucose, taurine, caffeine, B-group vitamins. Boost your energy and focus instantly for your upcoming trips and adventures.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',30000,30,1,'2026-08-15 17:49:07',NULL),(7,'Fresh Orange Juice 300ml','Brand: Hotel Kitchen. Origin: Vietnam. Ingredients: 100% natural squeezed fresh oranges, no added sugar or preservatives. A healthy dose of Vitamin C to start your wonderful morning.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',40000,20,1,'2026-08-15 17:49:07',NULL),(8,'Lay\'s Classic Potato Chips','Brand: Lay\'s. Origin: USA. Ingredients: Potatoes, vegetable oil, salt. The perfectly crispy, salty, and universally loved midnight snack to pair with your favorite movie.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',25000,45,1,'2026-08-15 17:49:07',NULL),(9,'Oishi Spicy Shrimp Snacks','Brand: Oishi. Origin: Philippines. Ingredients: Wheat flour, tapioca starch, vegetable oil, shrimp extract, spicy seasoning. A classic and addictive spicy snack for all ages.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',20000,70,1,'2026-08-15 17:49:07',NULL),(10,'Shin Ramyun Cup Noodle','Brand: Nongshim. Origin: South Korea. Ingredients: Wheat flour, palm oil, potato starch, spicy beef broth powder, dried vegetables. A spicy and comforting Korean style instant ramen.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',35000,50,1,'2026-08-15 17:49:07',NULL),(11,'Vissan Premium Sausage','Brand: Vissan. Origin: Vietnam. Ingredients: Pork meat, chicken, starch, soy protein, spices. A ready-to-eat, high-protein snack that is both convenient and delicious.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',18000,80,1,'2026-08-15 17:49:07',NULL),(12,'ChocoPie Original','Brand: Orion. Origin: South Korea. Ingredients: Wheat flour, sugar, corn syrup, cocoa powder, marshmallow. A soft and delightful cake with a sweet marshmallow center.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',30000,40,1,'2026-08-15 17:49:07',NULL),(13,'Snickers Chocolate Bar','Brand: Mars. Origin: USA. Ingredients: Milk chocolate, peanuts, caramel, nougat. Satisfy your hunger instantly with this energy-packed chocolate bar.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',25000,60,1,'2026-08-15 17:49:07',NULL),(14,'M&M\'s Peanut Chocolate','Brand: Mars. Origin: USA. Ingredients: Milk chocolate, peanuts, sugar, cornstarch, colors. Colorful, fun, and delicious chocolate-coated peanuts for a quick sweet bite.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',28000,55,1,'2026-08-15 17:49:07',NULL),(15,'Da Nang Dried Beef Jerky','Brand: Local Specialty. Origin: Da Nang, Vietnam. Ingredients: Premium beef, garlic, chili, lemongrass, sugar, fish sauce. A spicy, savory, and extremely addictive local specialty.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',85000,25,1,'2026-08-15 17:49:07',NULL),(16,'Roasted Cashew Nuts','Brand: DanD. Origin: Binh Phuoc, Vietnam. Ingredients: 99% Cashew nuts, 1% sea salt. Healthy, crunchy, and premium quality nuts packed with essential nutrients.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',75000,30,1,'2026-08-15 17:49:07',NULL),(17,'Oreo Cookies Box 133g','Brand: Nabisco. Origin: USA. Ingredients: Wheat flour, sugar, palm oil, cocoa powder, vanilla extract. The classic chocolate sandwich cookies loved worldwide.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',35000,40,1,'2026-08-15 17:49:07',NULL),(18,'G7 Black Instant Coffee','Brand: Trung Nguyen. Origin: Vietnam. Ingredients: Pure roasted robusta coffee beans. A strong, authentic, and aromatic Vietnamese coffee to kickstart your brain.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',45000,50,1,'2026-08-15 17:49:07',NULL),(19,'Bia Saigon Special 330ml','Brand: Sabeco. Origin: Vietnam. Ingredients: Water, barley malt, hops. ABV: 4.9%. A famous local beer with a unique, refreshing, and smooth flavor profile.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',25000,45,1,'2026-08-15 17:49:07',NULL),(20,'Fresh Fruit Platter','Brand: Hotel Kitchen. Origin: Vietnam. Ingredients: Seasonal fresh fruits including watermelon, apple, dragon fruit, and grapes. Freshly washed, beautifully cut, and highly nutritious.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',90000,15,1,'2026-08-15 17:49:07',NULL),(21,'Colgate Toothbrush & Paste','Brand: Colgate. Set includes: 1 soft-bristle toothbrush and 1 mini toothpaste (20g). A complete dental care kit to keep your smile bright and breath fresh during your travels.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',40000,50,2,'2026-08-15 17:49:07',NULL),(22,'Gillette Disposable Razor','Brand: Gillette. Features: Twin blades with a lubricating strip. A sharp, precise, and extremely safe disposable razor for a clean and comfortable morning shave.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',35000,60,2,'2026-08-15 17:49:07',NULL),(23,'Gillette Shaving Foam 50g','Brand: Gillette. Features: Rich lather, sensitive skin formula, aloe vera extract. Provides a smooth, frictionless shaving experience while protecting your skin from irritation.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',65000,30,2,'2026-08-15 17:49:07',NULL),(24,'Clear Men Shampoo 70ml','Brand: Unilever. Features: Deep cleansing, anti-dandruff, cooling menthol. A travel-sized shampoo designed specifically for men to keep the scalp fresh and healthy.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',35000,45,2,'2026-08-15 17:49:07',NULL),(25,'Dove Body Wash 100ml','Brand: Unilever. Features: Deep moisture, NutriumMoisture technology, gentle floral scent. A highly moisturizing and fragrant body wash for a relaxing shower.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',40000,40,2,'2026-08-15 17:49:07',NULL),(26,'Listerine Mouthwash 100ml','Brand: Johnson & Johnson. Features: Cool mint flavor, kills 99.9% of bad breath germs. Essential for long-lasting fresh breath and excellent oral hygiene.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',45000,35,2,'2026-08-15 17:49:07',NULL),(27,'Nivea Roll-on Deodorant','Brand: Nivea. Features: 48-hour protection, zero alcohol, invisible formula. Keeps your underarms dry, fresh, and completely odor-free throughout the entire day.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',70000,25,2,'2026-08-15 17:49:07',NULL),(28,'Lifebuoy Hand Sanitizer 50ml','Brand: Unilever. Features: Contains 70% alcohol, Vitamin E, non-sticky. Kills 99.9% of germs instantly without water, ensuring your hands are always clean and safe.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',30000,50,2,'2026-08-15 17:49:07',NULL),(29,'Kotex Sanitary Pads (8 pcs)','Brand: Kimberly-Clark. Features: Ultra-thin, winged, highly absorbent core. Provides comfortable, secure, and leak-proof protection for your peace of mind.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',40000,40,2,'2026-08-15 17:49:07',NULL),(30,'Durex Invisible Condoms (3 pcs)','Brand: Durex. Features: Ultra-thin latex, lubricated, straight-walled shape. Premium quality and rigorously tested for maximum safety and intimacy.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',90000,30,2,'2026-08-15 17:49:07',NULL),(31,'Cotton Swabs Q-tips (100 pcs)','Brand: Q-tips. Features: 100% pure cotton, flexible paper sticks. Soft, hygienic, and highly versatile cotton buds for makeup removal or ear cleaning.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',15000,80,2,'2026-08-15 17:49:07',NULL),(32,'Makeup Remover Wipes (20 pcs)','Brand: Bifesta. Features: Alcohol-free, micellar water infused. Gentle and effective facial wipes that effortlessly remove stubborn waterproof makeup.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',55000,25,2,'2026-08-15 17:49:07',NULL),(33,'Travel Hair Comb & Brush','Brand: Miniso. Features: Compact folding design, anti-static bristles. A pocket-sized hair brush to easily untangle your hair and maintain your style anywhere.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',20000,40,2,'2026-08-15 17:49:07',NULL),(34,'Sunsilk Hair Conditioner 70ml','Brand: Unilever. Features: Smooth & Manageable formula, keratin yogurt nutria-complex. Ensures your hair remains incredibly soft, silky, and easy to comb.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',30000,35,2,'2026-08-15 17:49:07',NULL),(35,'Vaseline Lip Balm','Brand: Unilever. Features: Original petroleum jelly, sheer tint. Protects your lips from drying and cracking in air-conditioned hotel rooms or harsh weather.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',45000,30,2,'2026-08-15 17:49:07',NULL),(36,'Omo Liquid Detergent 100ml','Brand: Unilever. Features: Stain removal technology, floral fragrance. A convenient travel-size liquid detergent for washing small garments in your hotel sink.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',20000,50,3,'2026-08-15 17:49:07',NULL),(37,'Kleenex Facial Tissues Box','Brand: Kimberly-Clark. Features: 3-ply thickness, ultra-soft, 100 sheets. Premium, highly absorbent, and gentle tissue box for your everyday room needs.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',25000,60,3,'2026-08-15 17:49:07',NULL),(38,'Mosquito Repellent Spray 50ml','Brand: Remos. Features: DEET-based, aloe vera, lavender scent. Effectively protects you and your family from insect and mosquito bites during tropical nights.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',60000,25,3,'2026-08-15 17:49:07',NULL),(39,'Energizer AA Batteries (2 pcs)','Brand: Energizer. Features: Alkaline technology, long-lasting power. A reliable power supply for your cameras, shavers, or other portable electronic devices.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',35000,40,3,'2026-08-15 17:49:07',NULL),(40,'Travel Sewing Kit','Brand: Hotel Amenities. Includes: 6 thread colors, 2 needles, safety pins, buttons. A lifesaver for quick fixes and sudden wardrobe emergencies during your trip.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',15000,30,3,'2026-08-15 17:49:07',NULL),(41,'Premium Notebook A5','Brand: Moleskine Style. Features: 80 lined pages, PU leather cover, bookmark ribbon. Perfect to jot down your travel memories, schedules, or business notes.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',40000,30,4,'2026-08-15 17:49:07',NULL),(42,'Gel Pen Set (1 Black, 1 Blue)','Brand: Pentel. Features: 0.5mm tip, quick-drying ink, smooth glide. High-quality business pens for signing documents, filling out forms, or writing postcards.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',20000,50,4,'2026-08-15 17:49:07',NULL),(43,'Post-it Sticky Notes','Brand: 3M. Features: 3x3 inches, neon yellow, 100 sheets. Highly visible and adhesive, perfect for leaving quick reminders or messages in your room.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',15000,45,4,'2026-08-15 17:49:07',NULL),(44,'Small Office Scissors','Brand: Deli. Features: Stainless steel blades, ergonomic plastic handle. Compact and sharp scissors, extremely useful for opening stubborn packages or tags.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',25000,20,4,'2026-08-15 17:49:07',NULL),(45,'A4 Document Envelopes (3 pcs)','Brand: Double A. Features: Clear plastic, button closure, waterproof. Keep your important travel receipts, flight tickets, and business documents perfectly safe and organized.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',10000,60,4,'2026-08-15 17:49:07',NULL),(46,'Universal Travel Adapter','Brand: Baseus. Features: US/EU/UK/AU plugs, 2 USB ports, surge protection. A must-have gadget to safely fit your chargers into any electrical socket globally.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',150000,20,5,'2026-08-15 17:49:07',NULL),(47,'Fast Charging Cable (Type-C)','Brand: Anker. Features: 1-meter length, braided nylon, supports fast charging. A durable, high-speed data and charging cable for your modern Android devices.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',120000,25,5,'2026-08-15 17:49:07',NULL),(48,'iPhone Lightning Cable','Brand: Anker. Features: Apple MFi certified, 1-meter length. A premium, reliable charging cable to keep your iPhone or iPad fully powered throughout the day.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',150000,20,5,'2026-08-15 17:49:07',NULL),(49,'Standard Playing Cards','Brand: Bicycle. Features: Plastic-coated, classic poker size. Timeless and classic entertainment for a fun evening with friends and family inside the room.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',30000,40,5,'2026-08-15 17:49:07',NULL),(50,'Da Nang Souvenir Keychain','Brand: Local Crafters. Features: Metal alloy, Dragon Bridge miniature design. A beautiful, small, and memorable token from your wonderful trip to Central Vietnam.\n\nEnjoy the ultimate convenience directly in your hotel room. Whether you are unwinding after a long day of sightseeing, preparing for a business meeting, or simply relaxing late at night, this premium item is the perfect companion for your stay. We understand that traveling often means irregular schedules and sudden cravings. That is exactly why our 24/7 Hotel Mart is dedicated to providing you with immediate access to top-tier products at any hour.\n\nEvery item is carefully selected by our hospitality experts to meet rigorous international standards, ensuring absolute freshness, impeccable hygiene, and exceptional quality. Skip the hassle of stepping out into the busy city streets to find a local convenience store. With just a simple tap on our app, our professional room service team will deliver your order directly to your door within minutes. Elevate your vacation experience, stay comfortable, and treat yourself to the very best during your stay with us.',45000,50,5,'2026-08-15 17:49:07',NULL);
/*!40000 ALTER TABLE `products` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reviews`
--

DROP TABLE IF EXISTS `reviews`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `reviews` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `product_id` int NOT NULL,
  `orderid` int NOT NULL,
  `rating` int NOT NULL DEFAULT '5',
  `comment` text CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci,
  `image` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  `created_at` timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  KEY `product_id` (`product_id`),
  KEY `order_id` (`orderid`),
  CONSTRAINT `reviews_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE,
  CONSTRAINT `reviews_ibfk_2` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON DELETE CASCADE,
  CONSTRAINT `reviews_ibfk_3` FOREIGN KEY (`orderid`) REFERENCES `orders` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=34 DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reviews`
--

LOCK TABLES `reviews` WRITE;
/*!40000 ALTER TABLE `reviews` DISABLE KEYS */;
INSERT INTO `reviews` VALUES (27,1,1,72,5,'Sản phẩm rất tốt','thantien.jpg','2026-05-06 04:28:44'),(28,1,1,72,4,'Sản phẩm khá ổn','nuoc-khoang-lavie-500ml-500x500.webp','2026-05-06 14:50:30'),(29,1,1,72,3,'Tạm được, dùng ổn',NULL,'2026-05-06 14:50:30'),(30,1,1,72,2,'Không được như mong đợi',NULL,'2026-05-06 14:50:30'),(31,43,1,79,4,'High quality',NULL,'2026-05-20 07:00:14'),(32,45,5,81,5,'tt',NULL,'2026-05-24 01:55:25'),(33,44,1,83,4,'Good',NULL,'2026-05-28 08:24:51');
/*!40000 ALTER TABLE `reviews` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `roles`
--

DROP TABLE IF EXISTS `roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roles` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(30) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `created_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` timestamp NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `roles`
--

LOCK TABLES `roles` WRITE;
/*!40000 ALTER TABLE `roles` DISABLE KEYS */;
INSERT INTO `roles` VALUES (1,'admin','2025-11-17 07:11:58',NULL),(2,'staff','2026-08-14 15:11:50','2026-08-14 15:11:50'),(3,'user','2025-11-17 07:11:58',NULL);
/*!40000 ALTER TABLE `roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(30) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `username` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `email` varchar(50) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `password` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  `numberPhone` varchar(10) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci NOT NULL,
  `roleid` int NOT NULL,
  `create_at` timestamp NULL DEFAULT NULL,
  `updated_at` timestamp NULL DEFAULT NULL,
  `avatar` varchar(255) CHARACTER SET utf8mb3 COLLATE utf8mb3_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uc_username` (`username`),
  KEY `Users_Roles` (`roleid`),
  CONSTRAINT `Users_Roles` FOREIGN KEY (`roleid`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=49 DEFAULT CHARSET=utf8mb3 COLLATE=utf8mb3_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'Hồ Đức Mạnh','manhnovar','supermoffcial@gmail.com','25d55ad283aa400af464c76d713c07ad','0388730432',1,'2025-11-19 17:00:00','2025-12-03 01:10:53','1764724253_betta_hm_12.jpg'),(40,'Staff Bellboy','staff1@gmail.com','staff1@gmail.com','$2a$10$alPGuhtvjR1RYbmUgM6GReG1ybZ/0iKEKnKS98HXsbkkhLpIPDZBS','0989123456',2,'2025-12-11 17:00:00',NULL,NULL),(41,'Nguyen Van A','example@gmail.com','example@gmail.com','$2a$10$alPGuhtvjR1RYbmUgM6GReG1ybZ/0iKEKnKS98HXsbkkhLpIPDZBS','0123456789',3,'2026-05-06 01:15:50',NULL,NULL),(42,'Admin Hotel','phuc@gmail.com','phuc@gmail.com','$2a$10$mB7/zObgahE.MTZi0PSNdOHoXyGIbhrkMAF59SX.eGEFmMmzijfl6','',1,'2026-05-06 01:21:19',NULL,NULL),(43,'quy','quy@gmail.com','quy@gmail.com','$2a$10$sWsHsCNLFwVBBQB.VU4ahuS2tpVu1QMHFDGkrBFAotWh7DLGDylku','12345566',3,'2026-05-09 12:40:47',NULL,'1779265946210_temp_image_1779265865251.jpg'),(44,'Ngun Van phuc','quy2gmail.com','quy2@gmail.com','$2a$10$/TSFhHb3aWMR7ee/LP/sOethDR1GM8CaALZAr0VdXvEcm3DL87hou','0325863502',1,'2026-05-13 14:22:04',NULL,NULL),(45,'Thành viên mới','123@gmail.com','123@gmail.com','$2a$10$hBk3G4fdFwFopKKbFgmRVuQpzCRWwgJCWxA7qvBICV/0HsILhfDaG','1234567890',3,'2026-05-24 01:26:13',NULL,NULL),(46,'Thành viên mới','phuc1@gmail.com','phuc1@gmail.com','$2a$10$FBbCaDDroy7ZEmdP8r1a1OPXYtLbpzrdKuniUMGYTX41xsW9ZLhfS','0325863502',3,'2026-06-21 13:06:09',NULL,NULL),(47,'Thành viên mới','huy1@gmail.com','huy1@gmail.com','$2a$10$.PHQx0ktuklhaYb9aA0H/O8tViSLPP/tZpYmWe2aZAteQt6hSCtQO','0123456787',3,'2026-06-21 13:19:14',NULL,NULL),(48,'Van Phuc','phuc11@gmail.com','phuc11@gmail.com','$2a$10$amcNC9OQJDvlh4BUrSG.oO4/DTWD35K/.ChZvO7XRWOPRGmWIa5t6','0325863502',3,'2026-08-15 08:35:14',NULL,'1779265946210_temp_image_1779265865251.jpg');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Schema alignment columns required by Backend_Midori controllers & repositories
-- (added after positional seed inserts so fresh MySQL 8.0 imports work cleanly)
--
ALTER TABLE `users` ADD COLUMN `status` tinyint(1) NOT NULL DEFAULT '1';
ALTER TABLE `blogs`
  ADD COLUMN `status` tinyint(1) NOT NULL DEFAULT '1',
  ADD COLUMN `author` varchar(100) COLLATE utf8mb3_unicode_ci DEFAULT 'Admin',
  ADD COLUMN `updated_at` timestamp NULL DEFAULT NULL;
ALTER TABLE `products` ADD COLUMN `status` tinyint(1) NOT NULL DEFAULT '1';

--
-- View structure for `view_revenue_by_hotel`
-- (thống kê doanh thu theo khách sạn, đúng yêu cầu đề cương)
--

CREATE OR REPLACE VIEW `view_revenue_by_hotel` AS
SELECT
  h.id                                  AS hotel_id,
  h.name                                AS hotel_name,
  COUNT(DISTINCT o.id)                  AS total_orders,
  COALESCE(SUM(CASE WHEN o.status = 'paid' THEN o.total ELSE 0 END), 0) AS total_revenue,
  COALESCE(SUM(CASE WHEN o.status != 'paid' THEN 1 ELSE 0 END), 0)      AS unpaid_orders
FROM `hotels` h
LEFT JOIN `address` a ON a.`hotel_id` = h.`id`
LEFT JOIN `orders`  o ON o.`addressid` = a.`id`
GROUP BY h.id, h.name;

--
-- View structure for `view_staff_orders`
-- (dữ liệu gộp sẵn cho màn hình Nhân viên giao hàng)
--

CREATE OR REPLACE VIEW `view_staff_orders` AS
SELECT
  o.id             AS order_id,
  o.status         AS payment_status,
  o.deliveryStatus AS delivery_status,
  o.total          AS total_price,
  o.created_at     AS order_date,
  o.staff_id       AS staff_id,
  h.id             AS hotel_id,
  h.name           AS hotel_name,
  a.room_number    AS room_number,
  a.guest_name     AS guest_name,
  a.guest_phone    AS guest_phone,
  a.note           AS note,
  u.id             AS customer_id,
  u.name           AS customer_name
FROM `orders` o
JOIN `address` a ON a.`id` = o.`addressid`
JOIN `hotels`  h ON h.`id` = a.`hotel_id`
JOIN `users`   u ON u.`id` = o.`userId`;

/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-08-17  0:59:53